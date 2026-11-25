package sf.sfis.ifimsconnect.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Nullable BAS/BAE means unchanged; a supplied empty string is invalid. */
public record XmidsBeltRequest(
        @JsonProperty("URNO") String urno,
        @JsonProperty("ADID") String adid,
        @JsonProperty("STDT") String stdt,
        @JsonProperty("CSGN") String csgn,
        @JsonProperty("HOPO") String hopo,
        @JsonProperty("BLT1") String blt1,
        @JsonProperty("BLT2") String blt2,
        @JsonProperty("BAS1") String bas1,
        @JsonProperty("BAS2") String bas2,
        @JsonProperty("BAE1") String bae1,
        @JsonProperty("BAE2") String bae2) { }
