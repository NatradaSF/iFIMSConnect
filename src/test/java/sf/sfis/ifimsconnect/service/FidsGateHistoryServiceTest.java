package sf.sfis.ifimsconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsGateHistory;
import sf.sfis.ifimsconnect.repository.FidsGateHistoryRepository;

class FidsGateHistoryServiceTest {
    private final FidsGateHistoryRepository repository = mock(FidsGateHistoryRepository.class);
    private final FidsGateHistoryService service = new FidsGateHistoryService(repository);

    @Test void unchangedGatePreservesHistoryButExplicitClearUpdatesIt() {
        var flight = flight(0);
        var history = new FidsGateHistory();
        history.setNewgate1("A1");
        history.setNewgate2("A2");
        history.setOldgate1("A0");
        var timestamp = OffsetDateTime.now().minusHours(1);
        history.setUpdateTime(timestamp);
        when(repository.findById("1")).thenReturn(Optional.of(history));

        flight.setGtd1(" A1 ");
        assertThat(service.updateGateChangeHistory(flight)).isFalse();
        verify(repository, never()).save(any());
        assertThat(history.getOldgate1()).isEqualTo("A0");
        assertThat(history.getUpdateTime()).isEqualTo(timestamp);

        flight.setGtd1(" ");
        assertThat(service.updateGateChangeHistory(flight)).isTrue();
        verify(repository).save(history);
        assertThat(history.getOldgate1()).isEqualTo("A1");
        assertThat(history.getNewgate1()).isBlank();
        assertThat(history.getNewgate2()).isEqualTo("A2");
    }

    @Test void skipsUpdateBeforeCounterOpens() {
        var flight = flight(4);
        flight.setGtd1("A1");
        assertThat(service.updateGateChangeHistory(flight)).isFalse();
        verifyNoInteractions(repository);
    }

    @Test void removesHistoryOnTakeoffEvenWithoutGateOrSchedule() {
        var flight = flight(0);
        flight.setSobt(null);
        flight.setAtot("20261130030000");
        var history = new FidsGateHistory();
        when(repository.findById("1")).thenReturn(Optional.of(history));
        assertThat(service.updateGateChangeHistory(flight)).isTrue();
        verify(repository).delete(history);
    }

    private FidsAfttab flight(int hoursAhead) {
        var flight = new FidsAfttab();
        flight.setUrno(BigDecimal.ONE);
        flight.setSobt(LocalDateTime.now(ZoneOffset.UTC).plusHours(hoursAhead)
                .format(DateTimeFormatter.ofPattern("uuuuMMddHHmmss")));
        return flight;
    }
}
