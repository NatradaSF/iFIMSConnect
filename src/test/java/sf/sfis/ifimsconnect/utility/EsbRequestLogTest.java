package sf.sfis.ifimsconnect.utility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jms.JmsException;
import org.springframework.jms.core.JmsTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import sf.sfis.ifimsconnect.MQArtemisProducer;

class EsbRequestLogTest {
    /* @Test
    void payloadRemainsValidSingleLineJsonAndFailedSendIsNotReportedAsSuccess() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger("ESB_REQUEST_JSON");
        ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        logger.addAppender(events);
        String previous = MDC.get("esbRequestTraceId");
        MDC.put("esbRequestTraceId", "test-trace");
        try {
            String payload = "<root attr=\"value\">\nภาษาไทย</root>";
            EsbRequestLog.write("esb_received", "unknown", "BKK", null, payload, null);
            JmsTemplate jms = mock(JmsTemplate.class);
            JmsException failure = new JmsException("broker unavailable") { };
            doThrow(failure).when(jms).convertAndSend("test-queue", payload);
            assertThatThrownBy(() -> new MQArtemisProducer(jms)
                    .sendMessage("test-queue", "BKK", payload)).isSameAs(failure);

            assertThat(events.list).hasSize(2);
            ObjectMapper mapper = new ObjectMapper();
            for (ILoggingEvent event : events.list) {
                assertThat(event.getFormattedMessage()).doesNotContain("\n", "\r");
                var json = mapper.readTree(event.getFormattedMessage());
                assertThat(json.get("trace.id").asText()).isEqualTo("test-trace");
                assertThat(json.get("payload").asText()).isEqualTo(payload);
            }
            var sent = mapper.readTree(events.list.get(1).getFormattedMessage());
            assertThat(sent.get("event.outcome").asText()).isEqualTo("failure");
            assertThat(sent.get("queue").asText()).isEqualTo("test-queue");
        } finally {
            logger.detachAppender(events);
            events.stop();
            if (previous == null) MDC.remove("esbRequestTraceId");
            else MDC.put("esbRequestTraceId", previous);
        }
    } */
}
