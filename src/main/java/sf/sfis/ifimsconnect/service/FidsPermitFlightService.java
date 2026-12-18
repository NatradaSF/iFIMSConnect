package sf.sfis.ifimsconnect.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.model.FidsPermitFlight;
import sf.sfis.ifimsconnect.model.FidsPermit;
import sf.sfis.ifimsconnect.model.FidsPermitRoute;
import sf.sfis.ifimsconnect.repository.FidsAfttabRepository;

@Service
@RequiredArgsConstructor
public class FidsPermitFlightService {
    private static final DateTimeFormatter AFT_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HHmm");
    private final FidsAfttabRepository repository;

    public List<FidsPermitFlight> match(FidsPermit permit, List<FidsPermitRoute> routes) {
        List<FidsPermitFlight> result = new ArrayList<>();
        if (permit.getFlightNo() == null || (permit.getCarrierIata() == null && permit.getCarrierIcao() == null)
                || permit.getValidFrom() == null || permit.getValidTo() == null || routes.isEmpty()) {
            return result;
        }
        int maxNextDay = routes.stream().mapToInt(route ->
                Math.max(offset(route.getDepNextDay()), offset(route.getArrNextDay()))).max().orElse(0);
        String from = permit.getValidFrom().format(AFT_TIME);
        String to = permit.getValidTo().plusDays(maxNextDay + 1L).format(AFT_TIME);
        Set<BigDecimal> matched = new HashSet<>();
        for (FidsAfttab aft : repository.findPermitFlights(permit.getFlightNo(),
                queryCode(permit.getCarrierIata()), queryCode(permit.getCarrierIcao()), from, to)) {
            if (aft.getUrno() == null || !matched.add(aft.getUrno())) continue;
            match(permit, routes, aft).ifPresent(result::add);
        }
        return result;
    }

    public Optional<FidsPermitFlight> match(FidsPermit permit, List<FidsPermitRoute> routes, FidsAfttab aft) {
        LocalDateTime scheduled = scheduledTime(aft);
        if (aft.getUrno() == null || scheduled == null || permit.getValidFrom() == null
                || permit.getValidTo() == null || trim(permit.getFlightNo()).isEmpty()
                || !trim(permit.getFlightNo()).equals(trim(aft.getFltn()))
                || !carrierMatches(permit, aft) || !aircraftMatches(permit, aft)) return Optional.empty();
        boolean arrival = "A".equals(trim(aft.getAdid()));
        if (routes.stream().noneMatch(route -> matchesRoute(permit, route, aft, scheduled, arrival))) {
            return Optional.empty();
        }
        FidsPermitFlight link = new FidsPermitFlight();
        link.setFlightId(aft.getUrno());
        link.setPermitNumber(permit.getPermitNumber());
        link.setFidsPermit(permit);
        link.setPermitDate(scheduled.plusHours(7).toLocalDate().atStartOfDay());
        return Optional.of(link);
    }

    static LocalDateTime scheduledTime(FidsAfttab aft) {
        String time = switch (trim(aft.getAdid())) {
            case "A" -> trim(aft.getSibt());
            case "D" -> trim(aft.getSobt());
            default -> "";
        };
        if (!time.matches("[0-9]{14}")) return null;
        try {
            return LocalDateTime.parse(time, AFT_TIME);
        } catch (java.time.format.DateTimeParseException ex) {
            return null;
        }
    }

    private static boolean carrierMatches(FidsPermit permit, FidsAfttab aft) {
        String permitIcao = trim(permit.getCarrierIcao());
        String flightIcao = trim(aft.getAlc3());
        if (!permitIcao.isEmpty() && !flightIcao.isEmpty()) return permitIcao.equals(flightIcao);
        String permitIata = trim(permit.getCarrierIata());
        return !permitIata.isEmpty() && permitIata.equals(trim(aft.getAlc2()));
    }

    private static boolean matchesRoute(FidsPermit permit, FidsPermitRoute route,
            FidsAfttab aft, LocalDateTime scheduled, boolean arrival) {
        String home = arrival ? route.getArrAirportCodeIata() : route.getDepAirportCodeIata();
        String other = arrival ? route.getDepAirportCodeIata() : route.getArrAirportCodeIata();
        String scheduledTime = arrival ? route.getArrTime() : route.getDepTime();
        LocalDate operationDate = scheduled.toLocalDate().minusDays(
                offset(arrival ? route.getArrNextDay() : route.getDepNextDay()));
        if (home == null || other == null || !home.equals(trim(aft.getHopo()))
                || !other.equals(trim(arrival ? aft.getOrg3() : aft.getDes3()))
                || !scheduled.format(HHMM).equals(scheduledTime)
                || operationDate.isBefore(permit.getValidFrom().toLocalDate())
                || operationDate.isAfter(permit.getValidTo().toLocalDate())) return false;
        String dop = permit.getDayOfOperation();
        int day = operationDate.getDayOfWeek().getValue();
        return dop == null || (dop.length() >= day && dop.charAt(day - 1) == Character.forDigit(day, 10));
    }

    private static boolean aircraftMatches(FidsPermit permit, FidsAfttab aft) {
        String[] types = trim(permit.getAircraftType()).split("\\|", -1);
        String[] registrations = trim(permit.getRegn()).split("\\|", -1);
        if (types.length != registrations.length && types.length != 1 && registrations.length != 1) {
            throw new IllegalArgumentException("Aircraft and registration counts do not match");
        }
        for (int i = 0; i < Math.max(types.length, registrations.length); i++) {
            String type = trim(types[types.length == 1 ? 0 : i]);
            String registration = trim(registrations[registrations.length == 1 ? 0 : i]).replace("-", "");
            String actualRegistration = trim(aft.getRegn()).replace("-", "");
            if ((type.isEmpty() || trim(aft.getAct5()).isEmpty() || type.equals(trim(aft.getAct5())))
                    && (registration.isEmpty() || actualRegistration.isEmpty() || registration.equals(actualRegistration))) {
                return true;
            }
        }
        return false;
    }

    private static int offset(Integer offset) {
        return offset == null ? 0 : offset;
    }

    private static String queryCode(String code) {
        return code == null ? " " : code;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
