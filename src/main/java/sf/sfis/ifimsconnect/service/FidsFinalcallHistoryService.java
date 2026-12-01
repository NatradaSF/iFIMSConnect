package sf.sfis.ifimsconnect.service;

import java.sql.Timestamp;
import java.time.Instant;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsFinalcallHistory;
import sf.sfis.ifimsconnect.repository.FidsFinalcallHistoryRepository;

@Service
@RequiredArgsConstructor
public class FidsFinalcallHistoryService {
    private final FidsFinalcallHistoryRepository fidsFinalcallHistoryRepository;

    @Transactional
    public void updateFinalCallHistory(FidsAfttab flight) {
        if (flight.getUrno() == null || flight.getRemp() == null) return;

        String urno = flight.getUrno().toString();
        var existing = fidsFinalcallHistoryRepository.findById(urno);
        if ("FNC".equals(flight.getRemp().trim())) {
            if (existing.isPresent()) return;

            var history = new FidsFinalcallHistory();
            history.setUrno(urno);
            history.setUpdateTime(Timestamp.from(Instant.now()));
            fidsFinalcallHistoryRepository.save(history);
        } else {
            existing.ifPresent(fidsFinalcallHistoryRepository::delete);
        }
    }
}
