package sf.sfis.ifimsconnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;

class FposPermitConsumerTest {
    @Test
    void readsPermitAndEveryFlightAndLeg() throws Exception {
        TextMessage message = mock(TextMessage.class);
        try (InputStream input = getClass().getResourceAsStream("/SearchPermitDetail_RES.json")) {
            assertThat(input).as("Original FPOS response fixture").isNotNull();
            when(message.getText()).thenReturn(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        Logger logger = (Logger) LoggerFactory.getLogger(MQArtemisConsumer.class);
        ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        logger.addAppender(events);
        try {
            MQArtemisConsumer consumer = new MQArtemisConsumer();
            consumer.permitImportService = mock(sf.sfis.ifimsconnect.service.FidsPermitImportService.class);
            consumer.permitReconciliationService = mock(sf.sfis.ifimsconnect.service.FidsPermitReconciliationService.class);
            when(consumer.permitImportService.importPermit(any())).thenReturn(java.util.List.of("p1"));
            consumer.listenFposPermit(message);
            org.mockito.Mockito.verify(consumer.permitImportService).importPermit(any());
            org.mockito.Mockito.verify(consumer.permitReconciliationService).reconcileImportedPermits(java.util.List.of("p1"));
            var readEvents = events.list.stream().filter(event -> !event.getFormattedMessage()
                    .startsWith("FPOS mapped permit version:") && !event.getFormattedMessage()
                    .startsWith("FPOS matched AFTTAB:")).toList();
            assertThat(readEvents).hasSize(9); // Summary + four flights + four legs.
            assertThat(readEvents.get(0).getFormattedMessage()).contains(
                    "refID=001", "userID=XXXXX001", "permitNumber=ATD 10178/08/2021", "flights=4");
            String[] flightIds = {"13780", "13781", "13782", "13783"};
            String[] flightNumbers = {"30081", "30082", "30083", "30084"};
            String[] departures = {"WSSS", "VTBS", "WSSS", "VTBS"};
            String[] arrivals = {"VTBS", "WSSS", "VTBS", "WSSS"};
            String[] departureTimes = {"0600", "0900", "0800", "1100"};
            String[] arrivalTimes = {"0800", "1100", "1000", "1300"};
            for (int i = 0; i < flightIds.length; i++) {
                assertThat(readEvents.get(1 + i * 2).getFormattedMessage()).contains(
                        "fltID=" + flightIds[i], "fltNo=" + flightNumbers[i],
                        "validFrom=2021-08-02", "validTo=2021-08-31", "dop=1,2,3,4,5", "legs=1");
                assertThat(readEvents.get(2 + i * 2).getFormattedMessage()).contains(
                        "fltID=" + flightIds[i], "sequence=1", "depICAO=" + departures[i],
                        "arrICAO=" + arrivals[i], "etdUTC=" + departureTimes[i],
                        "etaUTC=" + arrivalTimes[i], "depNextDay=0", "arrNextDay=0");
            }
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }

    @Test
    void rejectsNonTextMalformedAndUnexpectedPayloads() throws Exception {
        MQArtemisConsumer consumer = new MQArtemisConsumer();
        assertThatThrownBy(() -> consumer.listenFposPermit(mock(Message.class))).isInstanceOf(IllegalArgumentException.class);
        TextMessage message = mock(TextMessage.class);
        for (String body : new String[]{"", "<xml/>", "{}", "{} {}"}) {
            when(message.getText()).thenReturn(body);
            assertThatThrownBy(() -> consumer.listenFposPermit(message)).isInstanceOf(Exception.class);
        }
    }
}
