package sf.sfis.ifimsconnect;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import sf.sfis.ifimsconnect.service.ESBResponseService;

class ArtemisReceiveLogTest {
    @Test void logsExactlyOnceWithCorrectQueueForSitaTriggerAndLegacyFlow() throws Exception {
        var service = mock(ESBResponseService.class);
        var consumer = new MQArtemisConsumer(); consumer.receiverService = service;
        var message = mock(TextMessage.class);
        String xml = "<MSG>original\ncontent</MSG>";
        when(message.getText()).thenReturn(xml);
        var logger = (Logger) LoggerFactory.getLogger("RECEIVED_XML");
        var appender = new ListAppender<ILoggingEvent>() {
            @Override protected void append(ILoggingEvent event) {
                event.prepareForDeferredProcessing(); super.append(event);
            }
        };
        appender.start(); logger.addAppender(appender);
        String previous = MDC.get("recvKey"); MDC.put("recvKey", "outer");
        try {
            consumer.listenSitaTrigger(message);
            consumer.listenTriggerBKK(message);
            consumer.listenFidsTriggerBKK(message);
            assertThat(appender.list).hasSize(3);
            String[] queues = {"AOS_SITA_OUT_BKK", "AOS_TRIGGER_OUT_BKK", "AQ_TO_FIDS_AOT_AOS_TST"};
            for (int index = 0; index < queues.length; index++) {
                assertThat(appender.list.get(index).getFormattedMessage()).isEqualTo(xml);
                assertThat(appender.list.get(index).getMDCPropertyMap().get("recvKey"))
                        .isEqualTo("BKK/receive-" + queues[index]);
            }
            verify(service).sendXMLtoESB("UFIS_OTHERS_OUT", "BKK", xml);
            verify(service).sendXMLtoESB("UFIS_TRIGGER_OUT", "BKK", xml);
            verify(service).convertXMLtoObject(xml);
            verifyNoMoreInteractions(service);
            assertThat(MDC.get("recvKey")).isEqualTo("outer");
        } finally {
            logger.detachAppender(appender); appender.stop();
            if (previous == null) MDC.remove("recvKey"); else MDC.put("recvKey", previous);
        }
    }
}
