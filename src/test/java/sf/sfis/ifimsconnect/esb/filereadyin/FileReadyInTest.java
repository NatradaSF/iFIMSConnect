package sf.sfis.ifimsconnect.esb.filereadyin;

import static org.assertj.core.api.Assertions.*;

import java.io.StringReader;
import java.io.StringWriter;
import javax.xml.transform.stream.StreamSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import javax.xml.namespace.QName;

class FileReadyInTest {
    private JAXBContext context() throws JAXBException {
        return JAXBContext.newInstance("sf.sfis.ifimsconnect.esb.filereadyin");
    }
    private MSG message(FILEACTION action, String content) {
        var factory = new ObjectFactory();
        var message = factory.createMSG();
        var batch = factory.createMSGBATCHFILEIN();
        var file = factory.createMSGBATCHFILEININFOBJFILEIN();
        file.setORIGIN("XMIDS");
        file.setFILENAME("flights.xml");
        file.setFILEACTION(action);
        file.setTIMESTAMP("20261125160000");
        file.setCONTENTIN(content);
        batch.setINFOBJFILEIN(file);
        message.setBATCHFILEIN(batch);
        return message;
    }

    @ParameterizedTest @EnumSource(FILEACTION.class)
    void roundTripsAllActionsWithEscapedContent(FILEACTION action) throws Exception {
        String content = "<flights>\nภาษาไทย & data\n</flights>";
        var marshaller = context().createMarshaller();
        var output = new StringWriter();
        marshaller.marshal(message(action, content), output);
        String xml = output.toString();
        assertThat(xml).contains("<BATCHFILE_IN>", "<INFOBJ_FILE_IN>", "<CONTENT_IN>", "&lt;flights&gt;")
                .doesNotContain("BATCHFILE_OUT", "CONTENT_OUT");
        var unmarshaller = context().createUnmarshaller();
        var file = ((MSG) unmarshaller.unmarshal(new StringReader(xml))).getBATCHFILEIN().getINFOBJFILEIN();
        assertThat(file.getORIGIN()).isEqualTo("XMIDS");
        assertThat(file.getFILENAME()).isEqualTo("flights.xml");
        assertThat(file.getFILEACTION()).isEqualTo(action);
        assertThat(file.getTIMESTAMP()).isEqualTo("20261125160000");
        assertThat(file.getCONTENTIN()).isEqualTo(content);
    }

    @Test void allowsAbsentOptionalBatch() throws Exception {
        var unmarshaller = context().createUnmarshaller();
        assertThat(((MSG) unmarshaller.unmarshal(new StringReader("<MSG/>"))).getBATCHFILEIN()).isNull();
    }

    @Test void readsBhsFileRequestExample() throws Exception {
        String xml = """
                <?xml version="1.0"?>
                <MSG><BATCHFILE_IN><INFOBJ_FILE_IN>
                  <ORIGIN>BHS</ORIGIN><FILENAME>BHSYN</FILENAME>
                  <FILEACTION>FILEREQUEST</FILEACTION><TIMESTAMP>20261027161740</TIMESTAMP>
                  <CONTENT_IN>REQF</CONTENT_IN>
                </INFOBJ_FILE_IN></BATCHFILE_IN></MSG>
                """;
        var file = ((MSG) context().createUnmarshaller().unmarshal(new StringReader(xml)))
                .getBATCHFILEIN().getINFOBJFILEIN();
        assertThat(file.getORIGIN()).isEqualTo("BHS");
        assertThat(file.getFILENAME()).isEqualTo("BHSYN");
        assertThat(file.getFILEACTION()).isEqualTo(FILEACTION.FILEREQUEST);
        assertThat(file.getTIMESTAMP()).isEqualTo("20261027161740");
        assertThat(file.getCONTENTIN()).isEqualTo("REQF");
    }

    @Test void supportsNamedFileTransferInType() throws Exception {
        var factory = new ObjectFactory();
        var transfer = factory.createFileTransferIN();
        var msg = factory.createFileTransferINMSG();
        var batch = factory.createFileTransferINMSGBATCHFILEIN();
        var file = factory.createFileTransferINMSGBATCHFILEININFOBJFILEIN();
        file.setORIGIN("IFIMS");
        file.setFILENAME("request.xml");
        file.setFILEACTION(FILEACTION.FILEREQUEST);
        file.setTIMESTAMP("20261125160000");
        file.setCONTENTIN("");
        batch.setINFOBJFILEIN(file);
        msg.setBATCHFILEIN(batch);
        transfer.setMSG(msg);
        var output = new StringWriter();
        context().createMarshaller().marshal(new JAXBElement<>(new QName("transfer"), FileTransferIN.class, transfer), output);
        var read = context().createUnmarshaller().unmarshal(new StreamSource(new StringReader(output.toString())), FileTransferIN.class);
        assertThat(read.getValue().getMSG().getBATCHFILEIN().getINFOBJFILEIN().getFILEACTION()).isEqualTo(FILEACTION.FILEREQUEST);
    }
}
