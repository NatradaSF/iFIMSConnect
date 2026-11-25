package sf.sfis.ifimsconnect.utility;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Map;
import javax.xml.transform.stream.StreamSource;
import net.sf.saxon.s9api.*;

/** Shared, cached aos_inbound.xsl compiler for ESB and XMIDS. */
public final class AosInboundTransformer {
    private static final Processor PROCESSOR = new Processor(false);
    private static XsltExecutable executable;
    private AosInboundTransformer() { }

    private static synchronized XsltExecutable executable() throws Exception {
        if (executable == null) {
            try (var input = AosInboundTransformer.class.getResourceAsStream("/aos_inbound.xsl")) {
                if (input == null) throw new IllegalStateException("aos_inbound.xsl not found");
                executable = PROCESSOR.newXsltCompiler().compile(new StreamSource(input));
            }
        }
        return executable;
    }

    public static String transform(String xml, String currentDate) {
        try {
            var transformer = executable().load30();
            transformer.setStylesheetParameters(Map.of(new QName("currentDate"), new XdmAtomicValue(currentDate)));
            StringWriter result = new StringWriter();
            Serializer output = PROCESSOR.newSerializer(result);
            output.setOutputProperty(Serializer.Property.METHOD, "xml");
            output.setOutputProperty(Serializer.Property.INDENT, "yes");
            transformer.transform(new StreamSource(new StringReader(xml)), output);
            return result.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Could not transform MSG using aos_inbound.xsl", e);
        }
    }
}
