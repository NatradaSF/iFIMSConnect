package sf.sfis.ifimsconnect.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record XmidsCounterRequest(
        @JsonProperty("URNO") String urno,
        @JsonProperty("ADID") String adid,
        @JsonProperty("STDT") String stdt,
        @JsonProperty("CSGN") String csgn,
        @JsonProperty("HOPO") String hopo,
        @JsonProperty("CKIC") String ckic,
        @JsonProperty("FLNU") String flnu,
        @JsonProperty("CKEA") String ckea,
        @JsonProperty("DISP") String disp) { }
