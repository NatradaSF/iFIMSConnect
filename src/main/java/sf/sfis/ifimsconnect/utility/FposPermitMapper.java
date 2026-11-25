package sf.sfis.ifimsconnect.utility;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

import sf.sfis.ifimsconnect.model.FidsPermitVerFlt;

/** Partial entity mapping only; does not persist or match operational flights. */
public final class FposPermitMapper {
    private FposPermitMapper() { }

    public static List<FidsPermitVerFlt> toPermitVersions(FposPermitJson.Response response) {
        List<FidsPermitVerFlt> result = new ArrayList<>();
        if (response.type() == FposPermitJson.Type.NO_DETAIL) return result;
        JsonNode permit = response.permit();
        if (response.type() == FposPermitJson.Type.BLOCK) {
            result.add(map(permit, permit));
        } else {
            for (JsonNode flight : permit.path("fltLst")) result.add(map(permit, flight));
        }
        return result;
    }

    private static FidsPermitVerFlt map(JsonNode permit, JsonNode source) {
        FidsPermitVerFlt version = new FidsPermitVerFlt();
        version.setPermitNumber(text(permit, "pmtNo"));
        version.setValidFrom(date(source, "operDateFr"));
        version.setValidTo(date(source, "operDateTo"));
        version.setDayOfOperation(formatDop(text(source, "dop")));
        version.setReferencePermitNumber(text(source, "relatePmt"));
        return version;
    }

    static String formatDop(String dop) {
        if (dop == null) return null;
        char[] days = ".......".toCharArray();
        if (dop.isBlank()) return new String(days);
        for (String token : dop.split(",", -1)) {
            String day = token.trim();
            if (!day.matches("[1-7]")) throw new IllegalArgumentException("Invalid dop day: " + token);
            days[day.charAt(0) - '1'] = day.charAt(0);
        }
        return new String(days);
    }

    private static String text(JsonNode source, String field) {
        return source.hasNonNull(field) ? source.get(field).asText() : null;
    }

    private static LocalDateTime date(JsonNode source, String field) {
        String value = text(source, field);
        return value == null || value.isBlank() ? null : LocalDate.parse(value).atStartOfDay();
    }
}
