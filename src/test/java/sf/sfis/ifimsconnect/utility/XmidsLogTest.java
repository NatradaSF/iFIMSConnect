package sf.sfis.ifimsconnect.utility;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.dto.XmidsBeltRequest;
import sf.sfis.ifimsconnect.dto.XmidsGateRequest;
import sf.sfis.ifimsconnect.service.XmidsBeltService;
import sf.sfis.ifimsconnect.service.XmidsGateService;

class XmidsLogTest {
    private final ObjectMapper json = new ObjectMapper();

    private ListAppender<ILoggingEvent> capture() {
        var appender = new ListAppender<ILoggingEvent>() {
            @Override protected void append(ILoggingEvent event) {
                event.prepareForDeferredProcessing();
                super.append(event);
            }
        };
        appender.start();
        ((Logger) LoggerFactory.getLogger("XMIDS_JSON")).addAppender(appender);
        return appender;
    }
    private void close(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger("XMIDS_JSON")).detachAppender(appender);
        appender.stop();
    }
    private JsonNode event(ListAppender<ILoggingEvent> appender, int index) throws Exception {
        String line = appender.list.get(index).getFormattedMessage();
        assertThat(line).doesNotContain("\r", "\n");
        return json.readTree(line);
    }

    @Test void correlatesReceivedJsonAndSentXmlForBeltAndGateAndRestoresMdc() throws Exception {
        var appender = capture();
        String previous = MDC.get("xmidsLogKey");
        MDC.put("xmidsLogKey", "outer-context");
        try {
            var producer = mock(MQArtemisProducer.class);
            new XmidsBeltService(producer).send(new XmidsBeltRequest("123", "A", "20261125090000", "THA123",
                    " bkk ", "01", null, "20261125100000", null, null, null));
            new XmidsGateService(producer).send(new XmidsGateRequest("456", "D", "20261125090000", "THA456",
                    "CNX", null, "A2", null, null, null, "20261125110000", null, null));
            assertThat(appender.list).hasSize(4);
            for (int index : new int[]{0, 2}) {
                var received = event(appender, index);
                var sent = event(appender, index + 1);
                assertThat(received.path("event.action").asText()).isEqualTo("xmids_received");
                assertThat(received.path("payload").isObject()).isTrue();
                assertThat(sent.path("payload").asText()).contains("<pl_turn>");
                assertThat(sent.path("event.outcome").asText()).isEqualTo("success");
                assertThat(sent.path("trace.id").asText()).isEqualTo(received.path("trace.id").asText());
                assertThat(sent.path("@timestamp").asText()).isNotBlank();
            }
            assertThat(event(appender, 0).path("trace.id")).isNotEqualTo(event(appender, 2).path("trace.id"));
            assertThat(event(appender, 1).path("queue").asText()).isEqualTo("AOS_XMIDS_IN_BKK");
            assertThat(appender.list.get(0).getMDCPropertyMap().get("xmidsLogKey")).isEqualTo("receive/BKK/belt");
            assertThat(appender.list.get(3).getMDCPropertyMap().get("xmidsLogKey")).isEqualTo("send/CNX/gate");
            assertThat(MDC.get("xmidsLogKey")).isEqualTo("outer-context");
        } finally {
            close(appender);
            if (previous == null) MDC.remove("xmidsLogKey"); else MDC.put("xmidsLogKey", previous);
        }
    }

    @Test void failedMqSendIsLoggedWithXmlAndFailureAndStillThrows() throws Exception {
        var appender = capture();
        try {
            var producer = mock(MQArtemisProducer.class);
            var failure = new IllegalStateException("MQ unavailable");
            doThrow(failure).when(producer).sendMessage(anyString(), anyString(), anyString());
            assertThatThrownBy(() -> new XmidsGateService(producer).send(new XmidsGateRequest(
                    "456", "D", "20261125090000", "THA456", "DMK", null, null,
                    null, null, null, null, "20261125100000", null))).isSameAs(failure);
            assertThat(appender.list).hasSize(2);
            var failed = event(appender, 1);
            assertThat(failed.path("event.outcome").asText()).isEqualTo("failure");
            assertThat(failed.path("error.message").asText()).isEqualTo("MQ unavailable");
            assertThat(failed.path("payload").asText()).contains("pd_secondcall");
            assertThat(MDC.get("xmidsLogKey")).isNull();
        } finally { close(appender); }
    }

    @Test void rejectedInputHasNoSendEventAndCannotControlLogPath() throws Exception {
        var appender = capture();
        try {
            var producer = mock(MQArtemisProducer.class);
            assertThatThrownBy(() -> new XmidsBeltService(producer).send(new XmidsBeltRequest(
                    "123", "A", "20261125090000", "THA123", "../escape", "01", null,
                    "20261125100000", null, null, null))).isInstanceOf(IllegalArgumentException.class);
            assertThat(appender.list).hasSize(2);
            assertThat(event(appender, 1).path("event.action").asText()).isEqualTo("xmids_rejected");
            assertThat(event(appender, 1).path("event.outcome").asText()).isEqualTo("failure");
            assertThat(appender.list.get(1).getMDCPropertyMap().get("xmidsLogKey")).isEqualTo("receive/unknown/belt");
            verifyNoInteractions(producer);
        } finally { close(appender); }
    }

    @Test void actualXmidsAppenderWritesUtf8JsonToSeparateFiles(@TempDir Path temp) throws Exception {
        String config = Files.readString(Path.of("src/main/resources/logback-spring.xml"));
        String block = config.substring(config.indexOf("    <!-- XMIDS REST"), config.indexOf("    <root level="));
        block = block.replace("logs/xmids/", temp.toString().replace('\\', '/') + "/");
        var context = new LoggerContext();
        context.setMDCAdapter(MDC.getMDCAdapter());
        String previous = MDC.get("xmidsLogKey");
        try {
            var configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(new ByteArrayInputStream(("<configuration>" + block + "</configuration>")
                    .getBytes(StandardCharsets.UTF_8)));
            String line = json.writeValueAsString(Map.of("payload", "ภาษาไทย\n<pl_turn/>"));
            for (String operation : List.of("belt", "gate", "counter")) for (String direction : List.of("receive", "send")) {
                MDC.put("xmidsLogKey", direction + "/BKK/" + operation);
                context.getLogger("XMIDS_JSON").info(line);
                var lines = Files.readAllLines(temp.resolve(direction + "/BKK/" + operation + ".log"));
                assertThat(lines).containsExactly(line);
                assertThat(json.readTree(lines.get(0)).path("payload").asText()).contains("ภาษาไทย");
            }
            assertThat(context.getStatusManager().getCopyOfStatusList())
                    .noneMatch(status -> status.getLevel() == ch.qos.logback.core.status.Status.ERROR);
        } finally {
            context.stop();
            if (previous == null) MDC.remove("xmidsLogKey"); else MDC.put("xmidsLogKey", previous);
        }
    }
}
