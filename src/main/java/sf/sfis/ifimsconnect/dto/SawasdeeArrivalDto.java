package sf.sfis.ifimsconnect.dto;

import java.util.Map;

/** ARR dataset: field names and values come directly from the Redis ARR response. */
public final class SawasdeeArrivalDto extends SawasdeeRedisFlightDto {
    public SawasdeeArrivalDto(Map<String, String> fields) { super(fields); }
}
