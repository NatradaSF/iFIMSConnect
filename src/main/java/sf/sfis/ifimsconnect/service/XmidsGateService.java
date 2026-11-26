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
import sf.sfis.ifimsconnect.dto.XmidsGateRequest;
import sf.sfis.ifimsconnect.utility.AosInboundTransformer;
import sf.sfis.ifimsconnect.utility.XmidsLog;

@Service
@RequiredArgsConstructor
public class XmidsGateService {
    private static final String QUEUE_PREFIX = "AOS_XMIDS_IN_";
    private final MQArtemisProducer producer;

    public void send(XmidsGateRequest request) {
        var audit = XmidsLog.received("gate", request == null ? null : request.hopo(), request);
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

    public String toXml(XmidsGateRequest r) {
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
        Element flight = child(child(stream, "MSGOBJECTS"), "INFOBJ_FLIGHT");
        if (r.gd1x() != null || r.gd1y() != null) addGate(flight, 1, r.gtd1(), r.gd1x(), r.gd1y());
        if (r.gd2x() != null || r.gd2y() != null) addGate(flight, 2, r.gtd2(), r.gd2x(), r.gd2y());
        if (r.fcal() != null) value(flight, "FCAL", date(r.fcal(), "FCAL"));
        if (r.asbt() != null) value(flight, "ASBT", date(r.asbt(), "ASBT"));
        return AosInboundTransformer.transform(serialize(doc), "");
    }
    private static void validate(XmidsGateRequest r) {
        if (r == null) throw new IllegalArgumentException("JSON body is required");
        if (r.urno() == null || !r.urno().matches("[0-9]+") || new BigInteger(r.urno()).signum() <= 0)
            throw new IllegalArgumentException("URNO must be a positive integer");
        if (!"D".equals(r.adid())) throw new IllegalArgumentException("ADID must be D for departure gates");
        if (r.csgn() == null || r.csgn().isBlank()) throw new IllegalArgumentException("CSGN is required");
        normalizeHopo(r.hopo());
        if (r.gd1x() == null && r.gd2x() == null && r.gd1y() == null && r.gd2y() == null
                && r.fcal() == null && r.asbt() == null)
            throw new IllegalArgumentException("At least one GD1X, GD2X, GD1Y, GD2Y, FCAL or ASBT is required");
    }

    private static void addGate(Element payload, int slot, String code, String begin, String end) {
        if (code == null || code.isBlank() || "HOLD".equalsIgnoreCase(code.trim()))
            throw new IllegalArgumentException("GTD" + slot + " is required for the updated gate");
        value(payload, "GTD" + slot, code.trim());
        if (begin != null) value(payload, "GD" + slot + "X", date(begin, "GD" + slot + "X"));
        if (end != null) value(payload, "GD" + slot + "Y", date(end, "GD" + slot + "Y"));
    }
}
