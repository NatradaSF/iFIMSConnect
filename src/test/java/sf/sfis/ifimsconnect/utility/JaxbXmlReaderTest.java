package sf.sfis.ifimsconnect.utility;

import static org.assertj.core.api.Assertions.*;
import org.junit.jupiter.api.Test;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import sf.sfis.ifimsconnect.esb.realtimeinbound.MSG;

class JaxbXmlReaderTest {
    private static final JAXBContext CONTEXT = JaxbXmlReader.newContext(MSG.class);

    @Test void readsBothMessageShapesAndPreservesContent() throws Exception {
        var stream = JaxbXmlReader.read(CONTEXT, "<MSG><MSGSTREAM_IN><INFOBJ_GENERIC>"
                + "<MESSAGEORIGIN>BHS</MESSAGEORIGIN><HOPO>BKK</HOPO>"
                + "</INFOBJ_GENERIC><MSGOBJECTS/></MSGSTREAM_IN></MSG>", MSG.class);
        assertThat(stream.getMSGSTREAMIN().getINFOBJGENERIC().getHOPO()).isEqualTo("BKK");
        assertThat(stream.getBATCHFILEIN()).isNull();
        var batch = JaxbXmlReader.read(CONTEXT, "<MSG><BATCHFILE_IN><INFOBJ_FILE_IN>"
                + "<ORIGIN>BHS</ORIGIN><FILEACTION>FILEREQUEST</FILEACTION>"
                + "<CONTENT_IN><![CDATA[REQF\nภาษาไทย & <flight/>]]></CONTENT_IN>"
                + "</INFOBJ_FILE_IN></BATCHFILE_IN></MSG>", MSG.class);
        assertThat(batch.getBATCHFILEIN().getINFOBJFILEIN().getCONTENTIN())
                .isEqualTo("REQF\nภาษาไทย & <flight/>");
        assertThat(batch.getMSGSTREAMIN()).isNull();
    }

    @Test void rejectsEmptyMalformedUnexpectedRootAndDoctype() {
        for (String xml : new String[]{null, "", " ", "<MSG>", "<unexpected/>",
                "<!DOCTYPE MSG [<!ENTITY text 'injected'>]><MSG>&text;</MSG>",
                "<!DOCTYPE MSG SYSTEM 'file:///does-not-exist'><MSG/>"}) {
            assertThatThrownBy(() -> JaxbXmlReader.read(CONTEXT, xml, MSG.class))
                    .isInstanceOf(JAXBException.class);
        }
    }
}
