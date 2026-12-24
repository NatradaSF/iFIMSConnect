package sf.sfis.ifimsconnect.utility;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import sf.sfis.ifimsconnect.model.FidsPermitRoute;

import com.fasterxml.jackson.databind.JsonNode;

import sf.sfis.ifimsconnect.model.FidsPermit;

/** Partial entity mapping only; does not persist or match operational flights. */
public final class FposPermitMapper {
    private FposPermitMapper() { }

    public static List<FidsPermit> toPermits(FposPermitJson.Response response) {
        List<FidsPermit> result = new ArrayList<>();
        if (response.type() == FposPermitJson.Type.NO_DETAIL) return result;
        JsonNode permit = response.permit();
        if (response.type() == FposPermitJson.Type.BLOCK) {
            result.add(map(response, permit));
        } else {
            for (JsonNode flight : permit.path("fltLst")) result.add(map(response, flight));
        }
        return result;
    }

    private static FidsPermit map(FposPermitJson.Response response, JsonNode source) {
        JsonNode permit = response.permit();
        FidsPermit version = new FidsPermit();
        version.setPermitNumber(text(permit, "pmtNo"));
        version.setValidFrom(date(source, "operDateFr"));
        version.setValidTo(date(source, "operDateTo"));
        version.setDayOfOperation(formatDop(text(source, "dop")));
        version.setReferencePermitNumber(text(source, "relatePmt"));
        version.setPermitDate(date(permit, "apvDate"));
        version.setFposFlightId(text(source, "fltID"));
        version.setFlightNo(text(source, "fltNo"));
        version.setCarrierIata(text(source, "carrierIATA"));
        version.setCarrierIcao(text(source, "carrierICAO"));
        version.setRequestType(text(permit, "reqType"));
        version.setOperationCategory(switch (response.type()) {
            case SCHEDULE -> "S";
            case NON_SCHEDULE -> "N";
            case BLOCK -> "B";
            default -> throw new IllegalArgumentException("No permit detail");
        });
        version.setPermitStatus(text(source, "refAction") == null ? "A" : text(source, "refAction"));
        if (!version.getPermitStatus().matches("[AORCS]")) {
            throw new IllegalArgumentException("Invalid refAction: " + version.getPermitStatus());
        }
        if (response.type() == FposPermitJson.Type.SCHEDULE) {
            version.setAircraftType(text(source, "acftICAO"));
            version.setRegn(registration(text(source, "regNo")));
        } else {
            JsonNode aircraft = response.type() == FposPermitJson.Type.BLOCK
                    ? permit.path("blockAcftLst") : permit.path("acftLst");
            version.setAircraftType(joinAircraftField(aircraft, "acftICAO"));
            version.setRegn(registration(joinAircraftField(aircraft, "regNo")));
        }
        version.setSeason(text(permit, "season"));
        version.setObligationRemark(join(permit.path("conditionLst"), "condition", "\n"));
        version.setPermitRemark(join(permit.path("noteLst"), "note", "\n"));
        return version;
    }

    public static List<FidsPermitRoute> toRoutes(JsonNode source, FidsPermit permit) {
        List<FidsPermitRoute> routes = new ArrayList<>();
        for (JsonNode leg : source.path("rteBreak")) {
            FidsPermitRoute route = new FidsPermitRoute();
            route.setFidsPermit(permit);
            route.setLegSequence(routes.size() + 1);
            route.setDepAirportCodeIata(text(leg, "depIATA"));
            route.setDepAirportCodeIcao(text(leg, "depICAO"));
            route.setDepTime(text(leg, "etdUTC"));
            route.setDepNextDay(number(leg, "etdNextday"));
            route.setArrAirportCodeIata(text(leg, "arrIATA"));
            route.setArrAirportCodeIcao(text(leg, "arrICAO"));
            route.setArrTime(text(leg, "etaUTC"));
            route.setArrNextDay(number(leg, "etaNextday"));
            routes.add(route);
        }
        return routes;
    }

    private static Integer number(JsonNode source, String field) {
        String value = text(source, field);
        if (value == null) return null;
        int number = Integer.parseInt(value);
        if (number < 0) throw new IllegalArgumentException("Invalid " + field + ": " + value);
        return number;
    }

    // Preserve positions even when an optional aircraft field is missing.
    private static String joinAircraftField(JsonNode aircraft, String field) {
        List<String> values = StreamSupport.stream(aircraft.spliterator(), false)
                .map(node -> node.path(field).asText("").trim()).toList();
        return values.stream().allMatch(String::isEmpty) ? null : String.join("|", values);
    }

    private static String join(JsonNode nodes, String field, String separator) {
        String result = StreamSupport.stream(nodes.spliterator(), false)
                .map(node -> text(node, field)).filter(value -> value != null)
                .collect(Collectors.joining(separator));
        return result.isEmpty() ? null : result;
    }

    static String registration(String value) {
        return value == null ? null : value.replace("-", "").trim();
    }

    static String formatDop(String dop) {
        if (dop == null) return null;
        char[] days = "-------".toCharArray();
        if (dop.isBlank()) return new String(days);
        for (String token : dop.split(",", -1)) {
            String day = token.trim();
            if (!day.matches("[1-7]")) throw new IllegalArgumentException("Invalid dop day: " + token);
            days[day.charAt(0) - '1'] = day.charAt(0);
        }
        return new String(days);
    }

    private static String text(JsonNode source, String field) {
        String value = source.hasNonNull(field) ? source.get(field).asText().trim() : "";
        return value.isEmpty() ? null : value;
    }

    private static LocalDateTime date(JsonNode source, String field) {
        String value = text(source, field);
        return value == null || value.isBlank() ? null : LocalDate.parse(value).atStartOfDay();
    }
}
