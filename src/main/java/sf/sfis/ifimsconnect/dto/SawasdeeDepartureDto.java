package sf.sfis.ifimsconnect.dto;

import java.util.Map;

/** DEP dataset: field names and values come directly from the Redis DEP response. */
public final class SawasdeeDepartureDto extends SawasdeeRedisFlightDto {
    public SawasdeeDepartureDto(Map<String, String> fields) { super(fields); }
}
