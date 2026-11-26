package sf.sfis.ifimsconnect.utility;

import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;

/** Shared JAXB reader. Contexts may be cached; parsers and unmarshallers stay per call. */
public final class JaxbXmlReader {
    private JaxbXmlReader() { }

    public static JAXBContext newContext(Class<?> type) {
        try {
            return JAXBContext.newInstance(type);
        } catch (JAXBException e) {
            throw new IllegalStateException("Failed to init JAXBContext for " + type.getName(), e);
        }
    }

    public static <T> T read(JAXBContext context, String xml, Class<T> type) throws JAXBException {
        if (xml == null || xml.isBlank()) throw new JAXBException("XML message is required");
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            var reader = factory.newSAXParser().getXMLReader();
            reader.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            reader.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var source = new SAXSource(reader, new InputSource(new StringReader(xml)));
            return type.cast(context.createUnmarshaller().unmarshal(source));
        } catch (ParserConfigurationException | SAXException e) {
            throw new JAXBException("Could not configure XML parser", e);
        }
    }
}
