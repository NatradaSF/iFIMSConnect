package sf.sfis.ifimsconnect.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.repository.FidsAfttabRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class FidsAfttabService {
    private final FidsAfttabRepository fidsAfttabRepository;
    private final TransactionTemplate transactions;
    private final FidsPermitReconciliationService permitService;

    public FidsAfttab saveFidsAfttab(FidsAfttab flight) {
        SavedFlight saved;
        try {
            log.info(flight.toString());
            saved = transactions.execute(status -> {
                FidsAfttab previous = fidsAfttabRepository.findForUpdate(flight.getUrno()).orElse(null);
                boolean relevantChange = permitChanged(previous, flight);
                // A managed previous row can be reused by save/merge.
                return new SavedFlight(fidsAfttabRepository.save(flight), relevantChange);
            });
        } catch (Exception e) {
            log.error("saveFidsAfttab: ", e);
            return flight;
        }
        if (saved.permitChanged()) permitService.reconcileOrRetry(saved.flight().getUrno());
        return saved.flight();
    }

    static boolean permitChanged(FidsAfttab previous, FidsAfttab current) {
        return previous == null || !PermitCriteria.of(previous).equals(PermitCriteria.of(current));
    }

    private record SavedFlight(FidsAfttab flight, boolean permitChanged) {}

    private record PermitCriteria(String flightNo, String carrierIata, String carrierIcao,
            String direction, String airport, String otherAirport, String scheduledTime,
            String aircraftType, String registration) {
        static PermitCriteria of(FidsAfttab flight) {
            String direction = value(flight.getAdid());
            boolean arrival = "A".equals(direction);
            return new PermitCriteria(value(flight.getFltn()), value(flight.getAlc2()), value(flight.getAlc3()),
                    direction, value(flight.getHopo()), value(arrival ? flight.getOrg3() : flight.getDes3()),
                    value(arrival ? flight.getSibt() : flight.getSobt()), value(flight.getAct5()),
                    value(flight.getRegn()).replace("-", ""));
        }

        private static String value(String s) {
            return s == null ? "" : s.trim();
        }
    }
}
