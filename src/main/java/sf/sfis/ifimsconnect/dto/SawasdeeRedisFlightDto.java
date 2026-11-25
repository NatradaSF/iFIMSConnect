package sf.sfis.ifimsconnect.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnyGetter;

/** Preserves the Redis field set per record instead of imposing the former AFTTAB contract. */
public abstract class SawasdeeRedisFlightDto {
    private final Map<String, String> fields;

    protected SawasdeeRedisFlightDto(Map<String, String> fields) {
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    @JsonAnyGetter
    public Map<String, String> fields() { return fields; }
}
