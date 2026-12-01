package sf.sfis.ifimsconnect.service;

import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsFinalcallHistory;
import sf.sfis.ifimsconnect.repository.FidsFinalcallHistoryRepository;

class FidsFinalcallHistoryServiceTest {
    @Test
    void preservesStartTimeOnRepeatedFinalCallAndDeletesOnExplicitClear() {
        var repository = mock(FidsFinalcallHistoryRepository.class);
        var service = new FidsFinalcallHistoryService(repository);
        var flight = mock(FidsAfttab.class);
        when(flight.getUrno()).thenReturn(BigDecimal.ONE);
        var history = new FidsFinalcallHistory();
        when(repository.findById("1")).thenReturn(Optional.of(history));

        service.updateFinalCallHistory(flight);
        verifyNoInteractions(repository);

        when(flight.getRemp()).thenReturn("FNC ");
        service.updateFinalCallHistory(flight);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());

        when(flight.getRemp()).thenReturn("");
        service.updateFinalCallHistory(flight);
        verify(repository).delete(history);
    }
}
