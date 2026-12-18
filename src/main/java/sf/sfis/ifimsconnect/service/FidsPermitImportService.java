package sf.sfis.ifimsconnect.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.model.FidsPermit;
import sf.sfis.ifimsconnect.model.FidsPermitRoute;
import sf.sfis.ifimsconnect.utility.FposPermitJson;
import sf.sfis.ifimsconnect.utility.FposPermitMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class FidsPermitImportService {
    private final EntityManager entityManager;
    private final FidsPermitFlightService flightService;
    private final FidsPermitReconciliationService reconciliationService;

    @Transactional
    public List<String> importPermit(FposPermitJson.Response response) {
        List<String> importedIds = new ArrayList<>();
        List<FidsPermit> permits = FposPermitMapper.toPermits(response);
        Set<String> keys = new HashSet<>();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        for (int i = 0; i < permits.size(); i++) {
            FidsPermit permit = permits.get(i);
            JsonNode source = response.type() == FposPermitJson.Type.BLOCK
                    ? response.permit() : response.permit().path("fltLst").get(i);
            if (response.type() != FposPermitJson.Type.BLOCK && permit.getFposFlightId() == null) {
                throw new IllegalArgumentException("FPOS flight ID is required");
            }
            if (permit.getValidFrom() == null || permit.getValidTo() == null
                    || permit.getValidTo().isBefore(permit.getValidFrom())) {
                throw new IllegalArgumentException("Invalid FPOS permit validity period");
            }
            String key = permit.getPermitNumber() + "\u001f" + permit.getOperationCategory()
                    + "\u001f" + permit.getFposFlightId();
            if (!keys.add(key)) throw new IllegalArgumentException("Duplicate FPOS flight ID in message");
            List<FidsPermitRoute> routes = FposPermitMapper.toRoutes(source, permit);
            enrich(permit, routes);
            FidsPermit saved = saveParent(permit, key, now);
            importedIds.add(saved.getId());
            // Replace the route snapshot in the same transaction.
            entityManager.flush();
            entityManager.createQuery("delete from FidsPermitRoute r where r.fidsPermit.id = :id")
                    .setParameter("id", saved.getId()).executeUpdate();
            var existingLinks = entityManager.createQuery("""
                    select f from FidsPermitFlight f where f.fidsPermit.id = :id
                    """, sf.sfis.ifimsconnect.model.FidsPermitFlight.class)
                    .setParameter("id", saved.getId()).getResultList();
            for (FidsPermitRoute route : routes) {
                route.setFidsPermit(saved);
                route.setCreatedBy("FPOS");
                route.setCreatedDate(now);
                entityManager.persist(route);
            }
            var links = flightService.match(saved, routes);
            reconciliationService.syncLinks(existingLinks, links);
            log.info("FPOS permit imported: permit={} flightID={} routes={} matchedFlights={}",
                    saved.getPermitNumber(), saved.getFposFlightId(), routes.size(), links.size());
        }
        return importedIds;
    }

    private FidsPermit saveParent(FidsPermit permit, String key, LocalDateTime now) {
        var existing = entityManager.createQuery("""
                select p from FidsPermit p
                where p.dataSource = 'FPOS' and p.permitNumber = :number and p.operationCategory = :category
                  and (p.fposFlightId = :flightId or (p.fposFlightId is null and :flightId is null))
                """, FidsPermit.class)
                .setParameter("number", permit.getPermitNumber())
                .setParameter("category", permit.getOperationCategory())
                .setParameter("flightId", permit.getFposFlightId())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (existing.size() > 1) throw new IllegalStateException("Duplicate existing FPOS permit: " + key);
        if (existing.isEmpty()) {
            permit.setId(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString());
            permit.setCreatedBy("FPOS");
            permit.setCreatedDate(now);
            entityManager.persist(permit);
            return permit;
        }
        var previous = existing.get(0);
        permit.setId(previous.getId());
        permit.setCreatedBy(previous.getCreatedBy());
        permit.setCreatedDate(previous.getCreatedDate());
        permit.setUpdatedBy("FPOS");
        permit.setUpdatedDate(now);
        return entityManager.merge(permit);
    }

    private void enrich(FidsPermit permit, List<FidsPermitRoute> routes) {
        if (permit.getSeason() != null) {
            var seasons = entityManager.createNativeQuery("""
                    select distinct trim(SEAS) from FIDS_SEATAB
                    where upper(trim(BEME)) = upper(:season) or upper(trim(SEAS)) = upper(:season)
                    """).setParameter("season", permit.getSeason()).getResultList();
            if (seasons.size() != 1) throw new IllegalArgumentException("Unknown or ambiguous FPOS season: " + permit.getSeason());
            permit.setSeason(seasons.get(0).toString());
        }
        List<String> airports = new ArrayList<>();
        Set<String> countries = new HashSet<>();
        boolean unknownCountry = false;
        for (FidsPermitRoute route : routes) {
            Airport dep = resolveAirport(route.getDepAirportCodeIata(), route.getDepAirportCodeIcao());
            Airport arr = resolveAirport(route.getArrAirportCodeIata(), route.getArrAirportCodeIcao());
            route.setDepAirportCodeIata(dep.iata());
            route.setArrAirportCodeIata(arr.iata());
            route.setDepAirportCodeIcao(dep.icao());
            route.setArrAirportCodeIcao(arr.icao());
            route.setHopo(homeAirport(dep.iata(), arr.iata()));
            if (permit.getHOPO() == null) permit.setHOPO(route.getHopo());
            appendAirport(airports, dep);
            appendAirport(airports, arr);
            if (dep.country() == null || arr.country() == null) unknownCountry = true;
            if (dep.country() != null) countries.add(dep.country());
            if (arr.country() != null) countries.add(arr.country());
        }
        if (!airports.isEmpty()) permit.setRoute(String.join("-", airports));
        if (countries.size() > 1) permit.setInterDom("I");
        else if (!unknownCountry && countries.size() == 1) permit.setInterDom("D");
    }

    private Airport resolveAirport(String iata, String icao) {
        List<?> rows = entityManager.createNativeQuery("""
                select distinct trim(APC3), trim(APC4), trim(LAND) from FIDS_APTTAB
                where (trim(APC3) = :iata or trim(APC4) = :icao)
                """).setParameter("iata", iata).setParameter("icao", icao).getResultList();
        if (rows.isEmpty()) return new Airport(iata, icao, null);
        if (rows.size() != 1) throw new IllegalArgumentException("Ambiguous FPOS airport: " + iata + "/" + icao);
        Object[] row = (Object[]) rows.get(0);
        return new Airport(iata == null ? (String) row[0] : iata,
                icao == null ? (String) row[1] : icao, (String) row[2]);
    }

    private static void appendAirport(List<String> airports, Airport airport) {
        String code = airport.iata() == null ? airport.icao() : airport.iata();
        if (code != null && (airports.isEmpty() || !code.equals(airports.get(airports.size() - 1)))) airports.add(code);
    }

    private static String homeAirport(String dep, String arr) {
        List<String> homes = List.of("BKK", "DMK", "HKT", "CNX", "HDY", "CEI");
        if ("BKK".equals(dep) || "BKK".equals(arr)) return "BKK";
        if (dep != null && homes.contains(dep)) return dep;
        return arr != null && homes.contains(arr) ? arr : null;
    }

    private record Airport(String iata, String icao, String country) {}
}
