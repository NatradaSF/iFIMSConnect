package sf.sfis.ifimsconnect;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.test.util.ReflectionTestUtils;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import sf.sfis.ifimsconnect.controller.RedisController;
import sf.sfis.ifimsconnect.service.*;
import sf.sfis.ifimsconnect.utility.DateTimeFormatHelper;
import sf.sfis.ifimsconnect.utility.TranformFidsAfttab;

class SitaPassthroughTest {
    private final MQWebSphereProducer producer = mock(MQWebSphereProducer.class);
    private final DateTimeFormatHelper dates = mock(DateTimeFormatHelper.class);
    private final TranformFidsAfttab transform = mock(TranformFidsAfttab.class);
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
    private String sample() throws Exception {
        try (var stream = getClass().getResourceAsStream("/sita-ready.xml")) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    private TextMessage message(String xml) throws Exception {
        var message = mock(TextMessage.class);
        when(message.getText()).thenReturn(xml);
        return message;
    }

    @Test void usesBkkQueueRegardlessOfPayloadAirportWithoutFlightOrDatabaseProcessing() throws Exception {
        var consumer = consumer();
        for (String airport : new String[]{"BKK", "DMK", "CNX", "CEI", "HKT", "HDY"}) {
            String xml = sample().replace("<HOPO>BKK</HOPO>", "<HOPO>" + airport + "</HOPO>");
            consumer.listenSitaTrigger(message(xml));
            verify(producer).sendToMachine1("UFIS_OTHERS_OUT_BKK", "BKK", xml);
        }
        verifyNoMoreInteractions(producer);
        verifyNoInteractions(dates, transform, flights, counters, gates, mock(FidsBayHistoryService.class), calls, redis);
    }

    @Test void preservesWhitespaceEntitiesAndSourceOriginAndRestoresLogContext() throws Exception {
        String xml = sample().replace("=TEXT\n", "=TEXT\r\nภาษาไทย &amp; &#65;\n");
        String previous = MDC.get("recvKey");
        MDC.put("recvKey", "outer");
        try {
            consumer().listenSitaTrigger(message(xml));
            verify(producer).sendToMachine1("UFIS_OTHERS_OUT_BKK", "BKK", xml);
            assertThat(MDC.get("recvKey")).isEqualTo("outer");
        } finally {
            if (previous == null) MDC.remove("recvKey"); else MDC.put("recvKey", previous);
        }
    }

    @Test void rejectsEmptyAndWrongMessageTypeWithoutSending() throws Exception {
        var consumer = consumer();
        for (String xml : new String[]{null, "", " "}) {
            assertThatThrownBy(() -> consumer.listenSitaTrigger(message(xml))).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> consumer.listenSitaTrigger(mock(Message.class))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(producer);
    }

    @Test void forwardsWithoutRequiringAirportMetadata() throws Exception {
        String xml = sample().replace("<HOPO>BKK</HOPO>", "");
        consumer().listenSitaTrigger(message(xml));
        verify(producer).sendToMachine1("UFIS_OTHERS_OUT_BKK", "BKK", xml);
        verifyNoMoreInteractions(producer);
    }

    @Test void propagatesSendFailureToListenerContainer() throws Exception {
        var failure = new IllegalStateException("MQ unavailable");
        doThrow(failure).when(producer).sendToMachine1(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> consumer().listenSitaTrigger(message(sample()))).isSameAs(failure);
    }
}
