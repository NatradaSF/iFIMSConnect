package sf.sfis.ifimsconnect;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import jakarta.jms.BytesMessage;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import sf.sfis.ifimsconnect.service.ESBRequestService;

class DataSyncRoutingTest {
    private static final String XML = """
            <?xml version="1.0"?>
            <MSG>
              <BATCHFILE_IN><INFOBJ_FILE_IN>
                <ORIGIN>BHS</ORIGIN><FILENAME>BHSYN</FILENAME>
                <FILEACTION>FILEREQUEST</FILEACTION><TIMESTAMP>20261027161740</TIMESTAMP>
                <CONTENT_IN>REQF</CONTENT_IN>
              </INFOBJ_FILE_IN></BATCHFILE_IN>
            </MSG>
            """;
    private final MQArtemisProducer producer = mock(MQArtemisProducer.class);
    private final ESBRequestService service = spy(new ESBRequestService(producer));
    private MQWebSphereConsumer consumer() {
        var consumer = new MQWebSphereConsumer();
        consumer.receiverService = service;
        return consumer;
    }
    private TextMessage text(String xml) throws Exception {
        var message = mock(TextMessage.class);
        when(message.getText()).thenReturn(xml);
        return message;
    }
    @Test void forwardsBatchFileXmlUnchangedToArtemisOnly() throws Exception {
        consumer().listenBkkTrigger(text(XML));
        verify(producer).sendMessage("AOS_DATASYNC_IN_BKK", "BKK", XML);
        verifyNoMoreInteractions(producer);
    }
    @Test void forwardsPgDataSynchWithEmptyContentAndPreservesOriginalXml() throws Exception {
        String xml;
        try (var input = getClass().getResourceAsStream("/pg-datasynch-in.xml")) {
            xml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        var context = sf.sfis.ifimsconnect.utility.JaxbXmlReader.newContext(
                sf.sfis.ifimsconnect.esb.realtimeinbound.MSG.class);
        var msg = sf.sfis.ifimsconnect.utility.JaxbXmlReader.read(context, xml,
                sf.sfis.ifimsconnect.esb.realtimeinbound.MSG.class);
        var file = msg.getBATCHFILEIN().getINFOBJFILEIN();
        assertThat(file.getORIGIN()).isEqualTo("PG");
        assertThat(file.getFILENAME()).isEqualTo("PG_DATASYNCH");
        assertThat(file.getFILEACTION()).isEqualTo(sf.sfis.ifimsconnect.esb.filereadyin.FILEACTION.FILEREQUEST);
        assertThat(file.getTIMESTAMP()).isEqualTo("20261027173000");
        assertThat(file.getCONTENTIN()).isEmpty();
        consumer().listenBkkTrigger(text(xml));
        verify(producer).sendMessage("AOS_DATASYNC_IN_BKK", "BKK", xml);
        verifyNoMoreInteractions(producer);
    }
    @Test void serviceOwnsDataSyncRoutingAndRequiresSourceAirport() {
        service.processXmlMessage(XML, "CNX");
        verify(producer).sendMessage("AOS_DATASYNC_IN_CNX", "CNX", XML);
        verifyNoMoreInteractions(producer);
        assertThatThrownBy(() -> service.processXmlMessage(XML, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.processXmlMessage(XML, "unknown")).isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(producer);
    }
    @Test void routesBatchFileFromOtherAirportsAndNonTriggerQueues() throws Exception {
        var consumer = consumer();
        consumer.listenOtherTriggerDmk(text(XML));
        consumer.listenOtherTriggerCnx(text(XML));
        consumer.listenOtherTriggerCei(text(XML));
        consumer.listenOtherTriggerHkt(text(XML));
        consumer.listenOtherTriggerHdy(text(XML));
        for (String airport : new String[]{"DMK", "CNX", "CEI", "HKT", "HDY"}) {
            verify(producer).sendMessage("AOS_DATASYNC_IN_" + airport, airport, XML);
        }
        consumer.listenBkkOthers(text(XML));
        verify(producer).sendMessage("AOS_DATASYNC_IN_BKK", "BKK", XML);
        verifyNoMoreInteractions(producer);
    }
    @Test void nonTriggerQueueKeepsStreamFlowAndPropagatesBatchSendFailure() throws Exception {
        var consumer = consumer();
        String stream = "<MSG><MSGSTREAM_IN><INFOBJ_GENERIC/><MSGOBJECTS/></MSGSTREAM_IN></MSG>";
        doNothing().when(service).processXmlMessage(stream, "BKK");
        consumer.listenBkkOthers(text(stream));
        verify(service).processXmlMessage(stream, "BKK");
        verifyNoInteractions(producer);
        var failure = new IllegalStateException("Artemis down");
        doThrow(failure).when(producer).sendMessage(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> consumer.listenBkkOthers(text(XML))).isSameAs(failure);
    }
    @Test void forwardsBytesMessageEvenWhenReadInChunks() throws Exception {
        byte[] data = XML.getBytes(StandardCharsets.UTF_8);
        var message = mock(BytesMessage.class);
        when(message.getBodyLength()).thenReturn((long) data.length);
        int[] offset = {0};
        when(message.readBytes(any(byte[].class))).thenAnswer(call -> {
            byte[] buffer = call.getArgument(0);
            int count = Math.min(17, Math.min(buffer.length, data.length - offset[0]));
            System.arraycopy(data, offset[0], buffer, 0, count);
            offset[0] += count;
            return count;
        });
        consumer().listenBkkTrigger(message);
        verify(producer).sendMessage("AOS_DATASYNC_IN_BKK", "BKK", XML);
    }
    @Test void normalStreamAndBatchTextInsideContentKeepExistingFlow() throws Exception {
        String xml = "<MSG><MSGSTREAM_IN><INFOBJ_GENERIC/><MSGOBJECTS>"
                + "<CONTENT><![CDATA[<BATCHFILE_IN/>]]></CONTENT></MSGOBJECTS></MSGSTREAM_IN></MSG>";
        doNothing().when(service).processXmlMessage(xml, "BKK");
        consumer().listenBkkTrigger(text(xml));
        verify(service).processXmlMessage(xml, "BKK");
        verifyNoInteractions(producer);
    }
    @Test void failureAndInvalidXmlArePropagatedWithoutCallingFlightFlow() throws Exception {
        var failure = new IllegalStateException("Artemis down");
        doThrow(failure).when(producer).sendMessage(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> consumer().listenBkkTrigger(text(XML))).isSameAs(failure);
        assertThatThrownBy(() -> consumer().listenBkkTrigger(text("<MSG>"))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> consumer().listenBkkTrigger(text(
                "<!DOCTYPE MSG [<!ENTITY ext SYSTEM 'file:///does-not-exist'>]><MSG>&ext;</MSG>")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> consumer().listenBkkTrigger(text("<MSG><BATCHFILE_IN/><MSGSTREAM_IN/></MSG>")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test void realtimeMsgCanReadBatchFileFieldsThroughJaxb() throws Exception {
        var context = jakarta.xml.bind.JAXBContext.newInstance(
                sf.sfis.ifimsconnect.esb.realtimeinbound.MSG.class);
        var msg = (sf.sfis.ifimsconnect.esb.realtimeinbound.MSG) context.createUnmarshaller()
                .unmarshal(new java.io.StringReader(XML));
        assertThat(msg.getMSGSTREAMIN()).isNull();
        var file = msg.getBATCHFILEIN().getINFOBJFILEIN();
        assertThat(file.getORIGIN()).isEqualTo("BHS");
        assertThat(file.getFILENAME()).isEqualTo("BHSYN");
        assertThat(file.getFILEACTION()).isEqualTo(sf.sfis.ifimsconnect.esb.filereadyin.FILEACTION.FILEREQUEST);
        assertThat(file.getTIMESTAMP()).isEqualTo("20261027161740");
        assertThat(file.getCONTENTIN()).isEqualTo("REQF");
    }
}
