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
import sf.sfis.ifimsconnect.dto.XmidsCounterRequest;
import sf.sfis.ifimsconnect.utility.AosInboundTransformer;
import sf.sfis.ifimsconnect.utility.XmidsLog;

@Service
@RequiredArgsConstructor
public class XmidsCounterService {
    private static final String QUEUE_PREFIX = "AOS_XMIDS_IN_";
    private final MQArtemisProducer producer;

    public void send(XmidsCounterRequest request) {
        var audit = XmidsLog.received("counter", request == null ? null : request.hopo(), request);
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

    public String toXml(XmidsCounterRequest r) {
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
        value(flight, "CKIC", r.ckic().trim());
        value(flight, "FLNU", new BigInteger(r.flnu()).toString());
        if (r.ckea() != null) value(flight, "CKEA", date(r.ckea(), "CKEA"));
        if (r.disp() != null) value(flight, "DISP", r.disp().trim());
        return AosInboundTransformer.transform(serialize(doc), "");
    }
    private static void validate(XmidsCounterRequest r) {
        if (r == null) throw new IllegalArgumentException("JSON body is required");
        if (r.urno() == null || !r.urno().matches("[0-9]+") || new BigInteger(r.urno()).signum() <= 0)
            throw new IllegalArgumentException("URNO must be a positive integer");
        if (r.flnu() == null || !r.flnu().matches("[0-9]+") || new BigInteger(r.flnu()).signum() <= 0)
            throw new IllegalArgumentException("FLNU must be a positive integer");
        if (!"D".equals(r.adid())) throw new IllegalArgumentException("ADID must be D for departure counters");
        if (r.csgn() == null || r.csgn().isBlank()) throw new IllegalArgumentException("CSGN is required");
        normalizeHopo(r.hopo());
        if (r.ckic() == null || r.ckic().isBlank() || "HOLD".equalsIgnoreCase(r.ckic().trim()))
            throw new IllegalArgumentException("CKIC is required for the updated counter");
        if (r.ckea() == null && r.disp() == null)
            throw new IllegalArgumentException("At least one CKEA or DISP is required");
        if (r.disp() != null && r.disp().isBlank())
            throw new IllegalArgumentException("DISP must not be blank when supplied");
    }
}
