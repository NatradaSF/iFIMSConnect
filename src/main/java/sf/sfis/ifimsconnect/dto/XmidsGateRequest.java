package sf.sfis.ifimsconnect.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Only supplied time fields are updated. */
public record XmidsGateRequest(
        @JsonProperty("URNO") String urno,
        @JsonProperty("ADID") String adid,
        @JsonProperty("STDT") String stdt,
        @JsonProperty("CSGN") String csgn,
        @JsonProperty("HOPO") String hopo,
        @JsonProperty("GTD1") String gtd1,
        @JsonProperty("GTD2") String gtd2,
        @JsonProperty("GD1X") String gd1x,
        @JsonProperty("GD2X") String gd2x,
        @JsonProperty("GD1Y") String gd1y,
        @JsonProperty("GD2Y") String gd2y,
        @JsonProperty("FCAL") String fcal,
        @JsonProperty("ASBT") String asbt) { }
