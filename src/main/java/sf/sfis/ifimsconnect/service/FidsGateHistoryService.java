package sf.sfis.ifimsconnect.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsGateHistory;
import sf.sfis.ifimsconnect.repository.FidsGateHistoryRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class FidsGateHistoryService {
    private static final DateTimeFormatter SOBT_FORMAT = DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final ZoneId BANGKOK = ZoneId.of("Asia/Bangkok");
    private final FidsGateHistoryRepository repository;

    @Transactional
    public boolean updateGateChangeHistory(FidsAfttab flight) {
        if (flight.getUrno() == null) return false;
        String urno = flight.getUrno().toString();
        if (flight.getAtot() != null && !flight.getAtot().isBlank()) {
            var history = repository.findById(urno);
            history.ifPresent(repository::delete);
            return history.isPresent();
        }
        if ((flight.getGtd1() == null && flight.getGtd2() == null) || flight.getSobt() == null) return false;

        OffsetDateTime now = OffsetDateTime.now(BANGKOK);
        try {
            var counterOpen = LocalDateTime.parse(flight.getSobt(), SOBT_FORMAT)
                    .atOffset(ZoneOffset.UTC).minusMinutes(180);
            if (now.isBefore(counterOpen)) return false;
        } catch (DateTimeParseException e) {
            log.warn("Invalid SOBT for gate history, URNO={}: {}", urno, flight.getSobt());
            return false;
        }

        var history = repository.findById(urno).orElseGet(FidsGateHistory::new);
        String previousGate1 = gate(history.getNewgate1());
        String previousGate2 = gate(history.getNewgate2());
        String gate1 = flight.getGtd1() == null ? previousGate1 : gate(flight.getGtd1());
        String gate2 = flight.getGtd2() == null ? previousGate2 : gate(flight.getGtd2());
        if (previousGate1.equals(gate1) && previousGate2.equals(gate2)) return false;

        history.setUrno(urno);
        history.setOldgate1(history.getNewgate1());
        history.setOldgate2(history.getNewgate2());
        history.setNewgate1(gate1.isEmpty() ? "     " : gate1);
        history.setNewgate2(gate2.isEmpty() ? "     " : gate2);
        history.setFlno(flight.getFlno());
        history.setHopo(flight.getHopo());
        history.setSobt(flight.getSobt());
        history.setUpdateTime(now);
        repository.save(history);
        return true;
    }

    private static String gate(String value) {
        return value == null ? "" : value.trim();
    }
}
