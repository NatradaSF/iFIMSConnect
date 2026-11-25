package sf.sfis.ifimsconnect.service;

import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;




final class XmidsXml {
    private XmidsXml() { }
    static final DateTimeFormatter COMPACT = DateTimeFormatter.ofPattern("uuuuMMddHHmmss").withResolverStyle(ResolverStyle.STRICT);
    static String normalizeHopo(String value) {
        if (value == null || !value.trim().matches("[a-zA-Z]{3}"))
            throw new IllegalArgumentException("HOPO is required and must be a 3-letter airport code");
        return value.trim().toUpperCase(java.util.Locale.ROOT);
    }

    static Element child(Element parent, String tag) {
        Document doc = parent.getOwnerDocument();
        Element element = doc.createElement(tag);
        parent.appendChild(element);
        return element;
    }

    static void value(Element parent, String tag, String text) {
        child(parent, tag).setTextContent(text); // DOM escapes XML special characters.
    }

    static String serialize(Document doc) {
        try {
            var transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            StringWriter output = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(output));
            return output.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Could not build XMIDS XML", e);
        }
    }

    static String date(String value, String field) {
        try {
            OffsetDateTime time = value != null && value.matches("[0-9]{14}")
                    ? LocalDateTime.parse(value, COMPACT).atOffset(ZoneOffset.UTC)
                    : OffsetDateTime.parse(value);
            return time.withOffsetSameInstant(ZoneOffset.UTC).format(COMPACT);
        } catch (Exception e) {
            throw new IllegalArgumentException(field + " must be yyyyMMddHHmmss (UTC) or ISO datetime with timezone");
        }
    }
}
