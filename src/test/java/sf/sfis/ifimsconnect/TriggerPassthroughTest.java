package sf.sfis.ifimsconnect;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.test.util.ReflectionTestUtils;
import sf.sfis.ifimsconnect.controller.RedisController;
import sf.sfis.ifimsconnect.service.*;
import sf.sfis.ifimsconnect.utility.DateTimeFormatHelper;
import sf.sfis.ifimsconnect.utility.TranformFidsAfttab;

class TriggerPassthroughTest {
    private final MQWebSphereProducer producer = mock(MQWebSphereProducer.class);
    private final TranformFidsAfttab transform = mock(TranformFidsAfttab.class);
    private final DateTimeFormatHelper dates = mock(DateTimeFormatHelper.class);
    private final FidsAfttabService flights = mock(FidsAfttabService.class);
    private final FidsCcatabService counters = mock(FidsCcatabService.class);
    private final FidsGateHistoryService gates = mock(FidsGateHistoryService.class);
    private final FidsFinalcallHistoryService calls = mock(FidsFinalcallHistoryService.class);
    private final RedisController redis = mock(RedisController.class);

    private MQArtemisConsumer consumer() {
        var consumer = new MQArtemisConsumer();
        consumer.receiverService = new ESBResponseService(dates, transform, flights, counters, gates, mock(FidsBayHistoryService.class), calls, redis, producer);
        ReflectionTestUtils.setField(consumer.receiverService, "webSphereEnabled", true);
        return consumer;
    }
    private TextMessage text(String xml) throws Exception {
        var message = mock(TextMessage.class);
        when(message.getText()).thenReturn(xml);
        return message;
    }
    @Test void forwardsOriginalXmlToTriggerWithoutFlightDatabaseOrRedisProcessing() throws Exception {
        String xml = "<?xml version=\"1.0\"?>\r\n<MSG>\n  <BATCHFILE_OUT><INFOBJ_FILE_OUT>"
                + "<ORIGIN>BHS</ORIGIN><FILENAME>BHSYN</FILENAME>"
                + "<CONTENT_OUT><![CDATA[ภาษาไทย & <data/>]]></CONTENT_OUT>"
                + "</INFOBJ_FILE_OUT></BATCHFILE_OUT>\n</MSG>\n";
        String previous = MDC.get("recvKey");
        MDC.put("recvKey", "outer");
        try {
            consumer().listenTriggerBKK(text(xml));
            verify(producer).sendToMachine1("UFIS_TRIGGER_OUT_BKK", "BKK", xml);
            verifyNoMoreInteractions(producer);
            verifyNoInteractions(dates, transform, flights, counters, gates, mock(FidsBayHistoryService.class), calls, redis);
            assertThat(MDC.get("recvKey")).isEqualTo("outer");
        } finally {
            if (previous == null) MDC.remove("recvKey"); else MDC.put("recvKey", previous);
        }
    }
    @Test void rejectsEmptyAndNonTextMessages() throws Exception {
        var consumer = consumer();
        for (String xml : new String[]{null, "", " "}) {
            assertThatThrownBy(() -> consumer.listenTriggerBKK(text(xml))).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> consumer.listenTriggerBKK(mock(Message.class))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(producer);
    }
    @Test void sendFailureIsPropagatedToListenerContainer() throws Exception {
        var failure = new IllegalStateException("IBM MQ down");
        doThrow(failure).when(producer).sendToMachine1(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> consumer().listenTriggerBKK(text("<MSG/>"))).isSameAs(failure);
    }
}
