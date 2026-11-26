package sf.sfis.ifimsconnect.service;

import static sf.sfis.ifimsconnect.service.XmidsXml.*;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import lombok.RequiredArgsConstructor;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.dto.XmidsBeltRequest;
import sf.sfis.ifimsconnect.utility.AosInboundTransformer;
import sf.sfis.ifimsconnect.utility.XmidsLog;

@Service
@RequiredArgsConstructor
public class XmidsBeltService {
    private static final String QUEUE_PREFIX = "AOS_XMIDS_IN_";
    private final MQArtemisProducer producer;

    public void send(XmidsBeltRequest request) {
        var audit = XmidsLog.received("belt", request == null ? null : request.hopo(), request);
        String xml;
        String hopo;
        try {
            xml = toXml(request);
            hopo = normalizeHopo(request.hopo());
        } catch (RuntimeException e) {
            audit.rejected(request, e);
            throw e;
        }
        String queue = QUEUE_PREFIX + hopo;
        try {
            producer.sendMessage(queue, hopo, xml);
        } catch (RuntimeException e) {
            audit.sent(queue, xml, e);
            throw e;
        }
        audit.sent(queue, xml, null);
    }

    public String toXml(XmidsBeltRequest r) {
        validate(r);
        String scheduled = date(r.stdt(), "STDT");
        Document doc;
        try {
            doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        } catch (Exception e) {
            throw new IllegalStateException("Could not create XMIDS XML document", e);
        }
        Element msg = doc.createElement("MSG");
        doc.appendChild(msg);
        Element stream = child(msg, "MSGSTREAM_IN");
        Element generic = child(stream, "INFOBJ_GENERIC");
        value(generic, "MESSAGEORIGIN", "XMIDS");
        value(generic, "HOPO", normalizeHopo(r.hopo()));
        value(generic, "TIMESTAMP", LocalDateTime.now(ZoneOffset.UTC).format(COMPACT));
        value(generic, "URNO", new BigInteger(r.urno()).toString());
        value(generic, "ADID", r.adid());
        value(generic, "STDT", scheduled);
        value(generic, "CSGN", r.csgn());
        Element belt = child(child(stream, "MSGOBJECTS"), "INFOBJ_FLIGHT");
        if (r.bas1() != null || r.bae1() != null) addBelt(belt, 1, r.blt1(), r.bas1(), r.bae1());
        if (r.bas2() != null || r.bae2() != null) addBelt(belt, 2, r.blt2(), r.bas2(), r.bae2());
        return AosInboundTransformer.transform(serialize(doc), "");
    }
    private static void validate(XmidsBeltRequest r) {
        if (r == null) throw new IllegalArgumentException("JSON body is required");
        if (r.urno() == null || !r.urno().matches("[0-9]+") || new BigInteger(r.urno()).signum() <= 0)
            throw new IllegalArgumentException("URNO must be a positive integer");
        if (!"A".equals(r.adid())) throw new IllegalArgumentException("ADID must be A for arrival baggage belts");
        if (r.csgn() == null || r.csgn().isBlank()) throw new IllegalArgumentException("CSGN is required");
        normalizeHopo(r.hopo());
        if (r.bas1() == null && r.bas2() == null && r.bae1() == null && r.bae2() == null)
            throw new IllegalArgumentException("At least one BAS1, BAS2, BAE1 or BAE2 is required");
    }

    private static void addBelt(Element payload, int slot, String code, String first, String last) {
        if (code == null || code.isBlank() || "HOLD".equalsIgnoreCase(code.trim()))
            throw new IllegalArgumentException("BLT" + slot + " is required for the updated belt");
        value(payload, "BLT" + slot, code.trim());
        if (first != null) value(payload, "BAS" + slot, date(first, "BAS" + slot));
        if (last != null) value(payload, "BAE" + slot, date(last, "BAE" + slot));
    }
}
