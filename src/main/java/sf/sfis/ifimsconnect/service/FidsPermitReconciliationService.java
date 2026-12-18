package sf.sfis.ifimsconnect.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsPermit;
import sf.sfis.ifimsconnect.model.FidsPermitFlight;
import sf.sfis.ifimsconnect.model.FidsPermitRoute;

@Service
@RequiredArgsConstructor
@Slf4j
public class FidsPermitReconciliationService {
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HHmm");
    private final EntityManager entityManager;
    private final FidsPermitFlightService matcher;
    private final TransactionTemplate transactions;
    private final Set<BigDecimal> pending = ConcurrentHashMap.newKeySet();

    public void reconcileOrRetry(BigDecimal flightId) {
        if (flightId == null) return;
        try {
            transactions.executeWithoutResult(status -> reconcileFlight(flightId));
            pending.remove(flightId);
        } catch (RuntimeException ex) {
            pending.add(flightId);
            log.error("FPOS permit reconciliation failed for URNO {}; will retry", flightId, ex);
        }
    }

    @Scheduled(fixedDelay = 30000)
    public void retryFailedFlights() {
        // No database work when the retry set is empty.
        pending.stream().limit(100).toList().forEach(this::reconcileOrRetry);
    }

    void reconcileFlight(BigDecimal flightId) {
        FidsAfttab flight = entityManager.find(FidsAfttab.class, flightId, LockModeType.PESSIMISTIC_WRITE);
        if (flight == null) return;
        List<String> permitIds = candidateIds(flight);
        if (permitIds.isEmpty()) return;

        List<FidsPermit> permits = lockPermits(permitIds);
        Map<String, List<FidsPermitRoute>> routes = routesByPermit(permitIds);
        List<FidsPermitFlight> existing = entityManager.createQuery("""
                select f from FidsPermitFlight f
                where f.flightId = :urno and f.fidsPermit.id in :ids
                """, FidsPermitFlight.class)
                .setParameter("urno", flightId).setParameter("ids", permitIds).getResultList();
        Map<String, List<FidsPermitFlight>> links = existing.stream()
                .collect(Collectors.groupingBy(f -> f.getFidsPermit().getId()));
        for (FidsPermit permit : permits) {
            List<FidsPermitFlight> desired = matcher.match(permit,
                    routes.getOrDefault(permit.getId(), List.of()), flight).stream().toList();
            syncLinks(links.getOrDefault(permit.getId(), List.of()), desired);
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> candidateIds(FidsAfttab flight) {
        LocalDateTime scheduled = FidsPermitFlightService.scheduledTime(flight);
        String existing = """
                SELECT p.ID
                  FROM FIDS_PERMIT_FLIGHT f
                  JOIN FIDS_PERMIT p ON p.ID = f.ID_PERMIT
                 WHERE f.URNO = :urno AND p.DATA_SOURCE = 'FPOS'
                """;
        if (scheduled == null || blank(flight.getFltn()) || blank(flight.getHopo())
                || (blank(flight.getAlc3()) && blank(flight.getAlc2()))) {
            return entityManager.createNativeQuery(existing, String.class)
                    .setParameter("urno", flight.getUrno()).getResultList();
        }
        boolean arrival = "A".equals(flight.getAdid().trim());
        String homePort = arrival ? "ARR_AIRPORT_CODE_IATA" : "DEP_AIRPORT_CODE_IATA";
        String otherPort = arrival ? "DEP_AIRPORT_CODE_IATA" : "ARR_AIRPORT_CODE_IATA";
        String routeTime = arrival ? "ARR_TIME" : "DEP_TIME";
        String nextDay = arrival ? "ARR_NEXT_DAY" : "DEP_NEXT_DAY";
        String candidate = """
                SELECT p.ID
                  FROM FIDS_PERMIT p
                 WHERE p.DATA_SOURCE = 'FPOS'
                   AND p.FLIGHT_NO = :fltn
                   AND ((p.CARRIER_ICAO = :alc3)
                        OR ((p.CARRIER_ICAO IS NULL OR :alc3 IS NULL) AND p.CARRIER_IATA = :alc2))
                   AND p.VALID_FROM < :dayEnd
                   AND EXISTS (SELECT 1 FROM FIDS_PERMIT_ROUTE r
                                WHERE r.ID_PERMIT = p.ID
                                  AND r.%s = :home
                                  AND r.%s = :other
                                  AND r.%s = :hhmm
                                  AND p.VALID_FROM < CAST(:dayEnd AS DATE) - NVL(r.%s, 0)
                                  AND p.VALID_TO >= CAST(:dayStart AS DATE) - NVL(r.%s, 0))
                """.formatted(homePort, otherPort, routeTime, nextDay, nextDay);
        LocalDateTime dayStart = scheduled.toLocalDate().atStartOfDay();
        return entityManager.createNativeQuery(candidate + " UNION " + existing, String.class)
                .setParameter("fltn", flight.getFltn().trim())
                .setParameter("alc3", code(flight.getAlc3()))
                .setParameter("alc2", code(flight.getAlc2()))
                .setParameter("home", flight.getHopo().trim())
                .setParameter("other", code(arrival ? flight.getOrg3() : flight.getDes3()))
                .setParameter("hhmm", scheduled.format(HHMM))
                .setParameter("dayStart", dayStart).setParameter("dayEnd", dayStart.plusDays(1))
                .setParameter("urno", flight.getUrno()).getResultList();
    }

    private List<FidsPermit> lockPermits(List<String> ids) {
        return entityManager.createQuery("""
                select p from FidsPermit p where p.id in :ids and p.dataSource = 'FPOS' order by p.id
                """, FidsPermit.class).setParameter("ids", ids)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
    }

    private Map<String, List<FidsPermitRoute>> routesByPermit(List<String> ids) {
        return entityManager.createQuery("""
                select r from FidsPermitRoute r where r.fidsPermit.id in :ids
                """, FidsPermitRoute.class).setParameter("ids", ids).getResultList().stream()
                .collect(Collectors.groupingBy(r -> r.getFidsPermit().getId()));
    }

    // A second check after the FPOS transaction commits closes the concurrent arrival gap.
    public void reconcileImportedPermits(List<String> ids) {
        for (String id : ids) {
            transactions.executeWithoutResult(status -> {
                var permits = lockPermits(List.of(id));
                if (permits.isEmpty()) return;
                FidsPermit permit = permits.get(0);
                var routes = routesByPermit(List.of(id)).getOrDefault(id, List.of());
                var existing = entityManager.createQuery("""
                        select f from FidsPermitFlight f where f.fidsPermit.id = :id
                        """, FidsPermitFlight.class).setParameter("id", id).getResultList();
                syncLinks(existing, matcher.match(permit, routes));
            });
        }
    }

    // Preserve manual links and stable link IDs.
    void syncLinks(List<FidsPermitFlight> existing, List<FidsPermitFlight> desired) {
        Map<BigDecimal, FidsPermitFlight> wanted = new HashMap<>();
        for (FidsPermitFlight link : desired) wanted.put(link.getFlightId().stripTrailingZeros(), link);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        for (FidsPermitFlight link : existing) {
            if (link.getFlightId() == null) continue;
            FidsPermitFlight target = wanted.remove(link.getFlightId().stripTrailingZeros());
            if (!"FPOS".equals(link.getCreatedBy()) || !"M".equals(link.getMasterOrCs())) continue;
            if (target == null) {
                entityManager.remove(link);
            } else if (!Objects.equals(link.getPermitDate(), target.getPermitDate())
                    || !Objects.equals(link.getPermitNumber(), target.getPermitNumber())) {
                link.setPermitDate(target.getPermitDate());
                link.setPermitNumber(target.getPermitNumber());
                link.setUpdatedBy("FPOS");
                link.setUpdatedDate(now);
            }
        }
        for (FidsPermitFlight link : wanted.values()) {
            link.setCreatedBy("FPOS");
            link.setCreatedDate(now);
            entityManager.persist(link);
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String code(String value) {
        return blank(value) ? null : value.trim();
    }
}
