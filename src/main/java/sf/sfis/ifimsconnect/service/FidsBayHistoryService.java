package sf.sfis.ifimsconnect.service;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsBayHistory;
import sf.sfis.ifimsconnect.repository.FidsBayHistoryRepository;

@Service
@RequiredArgsConstructor
public class FidsBayHistoryService {
    private final FidsBayHistoryRepository repository;

    @Transactional
    public void updateBayChangeHistory(FidsAfttab flight) {
        if (flight.getUrno() == null || (flight.getPsta() == null && flight.getPstd() == null)) {
            return;
        }

        String urno = flight.getUrno().toString();
        var existing = repository.findById(urno);
        var history = existing.orElseGet(FidsBayHistory::new);
        String previousArrival = bay(history.getNewpsta());
        String previousDeparture = bay(history.getNewpstd());
        String arrival = flight.getPsta() == null ? previousArrival : bay(flight.getPsta());
        String departure = flight.getPstd() == null ? previousDeparture : bay(flight.getPstd());

        if (Objects.equals(previousArrival, arrival) && Objects.equals(previousDeparture, departure)) {
            return;
        }

        history.setUrno(urno);
        history.setOldpsta(previousArrival);
        history.setOldpstd(previousDeparture);
        history.setNewpsta(arrival);
        history.setNewpstd(departure);
        history.setFlno(flight.getFlno());
        history.setHopo(flight.getHopo());
        history.setUpdateTime(OffsetDateTime.now(ZoneId.of("Asia/Bangkok")));
        repository.save(history);
    }

    private static String bay(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
