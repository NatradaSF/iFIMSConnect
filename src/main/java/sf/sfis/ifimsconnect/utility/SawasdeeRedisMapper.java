package sf.sfis.ifimsconnect.utility;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import sf.sfis.ifimsconnect.dto.SawasdeeArrivalDto;
import sf.sfis.ifimsconnect.dto.SawasdeeDepartureDto;
import sf.sfis.ifimsconnect.dto.SawasdeeRedisFlightDto;

/** Copies the exact Redis field names; only normalizes null/numeric values to strings. */
public final class SawasdeeRedisMapper {
    private SawasdeeRedisMapper() { }

    public static SawasdeeRedisFlightDto map(JsonNode row, String ds, String hopo) {
        if (!row.isObject()) throw new IllegalArgumentException("Redis flight must be an object: " + ds + "/" + hopo);
        if (!"ARR".equals(ds) && !"DEP".equals(ds)) throw new IllegalArgumentException("Invalid DS: " + ds);
        Map<String, String> fields = new LinkedHashMap<>();
        row.fields().forEachRemaining(field -> {
            JsonNode value = field.getValue();
            if (!value.isValueNode()) throw new IllegalArgumentException("Expected scalar field: " + field.getKey());
            // Preserve source whitespace, local display times, pipe-separated text and unknown fields.
            fields.put(field.getKey(), value.isNull() ? "" : value.asText());
        });
        return "ARR".equals(ds) ? new SawasdeeArrivalDto(fields) : new SawasdeeDepartureDto(fields);
    }
}