package sf.sfis.ifimsconnect.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.utility.SawasdeeRedisMapper;

class SawasdeeScheduledServiceTest {
    private static final List<String> AIRPORTS = List.of("BKK", "DMK", "CNX", "CEI", "HKT", "HDY");
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void combinesSixAirportsIntoExactlyTwoMessages() throws Exception {
        var client = mock(SawasdeeRedisClient.class);
        var producer = mock(MQArtemisProducer.class);
        for (String ds : List.of("ARR", "DEP")) for (String airport : AIRPORTS) {
            var dto = SawasdeeRedisMapper.map(json.readTree("{\"URNO\":123,\"FLNO\":\"TG 123\",\"HOPO\":\"" + airport + "\",\"DS\":\"" + ds + "\"}"), ds, airport);
            when(client.fetch(ds, airport)).thenReturn(List.of(dto));
        }
        configuredService(client, producer).publishFlights();
        var queue = ArgumentCaptor.forClass(String.class);
        var body = ArgumentCaptor.forClass(String.class);
        verify(producer, times(2)).sendJsonMessage(queue.capture(), body.capture());
        assertThat(queue.getAllValues()).containsExactly("AQ_TO_FIDS_AOT_SAWASDEE_A", "AQ_TO_FIDS_AOT_SAWASDEE_D");
        for (int i = 0; i < 2; i++) {
            var rows = json.readTree(body.getAllValues().get(i));
            assertThat(rows.size()).isEqualTo(6);
            for (int j = 0; j < 6; j++) {
                assertThat(rows.get(j).get("HOPO").asText()).isEqualTo(AIRPORTS.get(j));
                assertThat(rows.get(j).get("DS").asText()).isEqualTo(i == 0 ? "ARR" : "DEP");
                rows.get(j).fields().forEachRemaining(field -> assertThat(field.getValue().isTextual()).isTrue());
            }
        }
        for (String ds : List.of("ARR", "DEP")) for (String airport : AIRPORTS) verify(client).fetch(ds, airport);
        verifyNoMoreInteractions(client, producer);
    }

    @Test
    void noPartialMessagesWhenOneEndpointFails() throws Exception {
        var client = mock(SawasdeeRedisClient.class);
        var producer = mock(MQArtemisProducer.class);
        when(client.fetch(anyString(), anyString())).thenReturn(List.of());
        when(client.fetch("DEP", "HDY")).thenThrow(new IllegalStateException("Endpoint unavailable"));
        assertThatThrownBy(() -> configuredService(client, producer).publishFlights())
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(producer);
    }

    @Test
    void emptyDatasetsStillProduceTwoEmptySnapshots() throws Exception {
        var client = mock(SawasdeeRedisClient.class);
        var producer = mock(MQArtemisProducer.class);
        when(client.fetch(anyString(), anyString())).thenReturn(List.of());
        configuredService(client, producer).publishFlights();
        verify(producer).sendJsonMessage("AQ_TO_FIDS_AOT_SAWASDEE_A", "[]");
        verify(producer).sendJsonMessage("AQ_TO_FIDS_AOT_SAWASDEE_D", "[]");
        verifyNoMoreInteractions(producer);
    }
    private SawasdeeScheduledService configuredService(SawasdeeRedisClient client, MQArtemisProducer producer) {
        var service = new SawasdeeScheduledService(client, producer);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "arrivalQueue", "AQ_TO_FIDS_AOT_SAWASDEE_A");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "departureQueue", "AQ_TO_FIDS_AOT_SAWASDEE_D");
        return service;
    }

}