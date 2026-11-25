package sf.sfis.ifimsconnect.utility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class FposPermitJsonTest {
    @Test
    void readsOriginalScheduleAndNormalizesTimes() throws Exception {
        try (var input = getClass().getResourceAsStream("/SearchPermitDetail_RES.json")) {
            assertThat(input).isNotNull();
            var result = FposPermitJson.parse(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            assertThat(result.type()).isEqualTo(FposPermitJson.Type.SCHEDULE);
            assertThat(result.permit().path("fltLst").size()).isEqualTo(4);
            assertThat(result.permit().path("conditionLst").size()).isEqualTo(6);
            assertThat(result.permit().path("fltLst").get(0).path("rteBreak").get(0).path("etdUTC").asText())
                    .isEqualTo("0600");
        }
    }

    @Test
    void readsSyntheticIcdNonScheduleWithWrapperSingletonsAndOptionalFlightNumber() throws Exception {
        var result = FposPermitJson.parse("""
            {"schPmtDetRes":{"header":{"refID":"NON-SCH-TEST"},"pmtDet":{"nonSch":{
              "pmtNo":"TEST-NON-SCHEDULE","condition":"Test condition",
              "fltLst":{"fltID":"1","aftICAO":"A320","RefFltID":"0",
                "rteBreak":{"etdUTC":"1300","etaUTC":"15:30"}},
              "acftLst":{"regNo":"TEST-REG","acftICAO":"A320"}
            }}}}
            """);
        assertThat(result.type()).isEqualTo(FposPermitJson.Type.NON_SCHEDULE);
        var flight = result.permit().path("fltLst").get(0);
        assertThat(flight.path("fltNo").isMissingNode()).isTrue();
        assertThat(flight.path("acftICAO").asText()).isEqualTo("A320");
        assertThat(flight.path("refFltID").asText()).isEqualTo("0");
        assertThat(flight.path("rteBreak").get(0).path("etaUTC").asText()).isEqualTo("1530");
        assertThat(result.permit().path("acftLst").size()).isEqualTo(1);
        assertThat(result.permit().path("conditionLst").get(0).path("condition").asText()).isEqualTo("Test condition");
    }

    @Test
    void readsSyntheticIcdBlockWithoutInventingFlightsOrLegs() throws Exception {
        var result = FposPermitJson.parse("""
            {"pmtDet":{"block":{"pmtNo":"TEST-BLOCK","operDateFr":"2026-11-01",
              "operDateTo":"2026-11-30","blockAcftLst":[{"acfID":"1","AcftModel":"TEST"}],
              "portLst":{"portName":"TEST PORT","lat":"13-46-00.00-N"}}}}
            """);
        assertThat(result.type()).isEqualTo(FposPermitJson.Type.BLOCK);
        assertThat(result.permit().has("fltLst")).isFalse();
        assertThat(result.permit().path("blockAcftLst").get(0).path("acftModel").asText()).isEqualTo("TEST");
        assertThat(result.permit().path("portLst").get(0).path("lat").asText()).isEqualTo("13-46-00.00-N");
    }

    @Test
    void acceptsNoDetailResponseAndRejectsAmbiguousOrMalformedStructures() throws Exception {
        assertThat(FposPermitJson.parse("{\"msg\":{\"msgCode\":\"TEST\",\"msgDesc\":\"No detail\"}}")
                .type()).isEqualTo(FposPermitJson.Type.NO_DETAIL);
        for (String body : new String[]{"{}", "[]", "{} {}", "null",
                "{\"pmtDet\":{\"sch\":{},\"block\":{}}}",
                "{\"pmtDet\":{\"block\":{\"pmtNo\":\"X\",\"blockAcftLst\":[],\"portLst\":[]}}}"}) {
            assertThatThrownBy(() -> FposPermitJson.parse(body)).isInstanceOf(Exception.class);
        }
    }
}
