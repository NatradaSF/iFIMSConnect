package sf.sfis.ifimsconnect.utility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class FposPermitMapperTest {
    @Test
    void formatsDopByDayPosition() {
        assertThat(FposPermitMapper.formatDop("1,2,3,4,5,6,7")).isEqualTo("1234567");
        assertThat(FposPermitMapper.formatDop("1,3,5,7")).isEqualTo("1-3-5-7");
        assertThat(FposPermitMapper.formatDop("7, 1,1")).isEqualTo("1-----7");
        assertThat(FposPermitMapper.formatDop("")).isEqualTo("-------");
        assertThat(FposPermitMapper.formatDop(null)).isNull();
        for (String invalid : new String[]{"0", "8", "1,x", "1,,2"}) {
            assertThatThrownBy(() -> FposPermitMapper.formatDop(invalid)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void mapsEachRealScheduleFlightAndKeepsMissingReferenceNull() throws Exception {
        try (var input = getClass().getResourceAsStream("/SearchPermitDetail_RES.json")) {
            assertThat(input).isNotNull();
            var versions = FposPermitMapper.toPermits(FposPermitJson.parse(
                    new String(input.readAllBytes(), StandardCharsets.UTF_8)));
            assertThat(versions).hasSize(4).allSatisfy(version -> {
                assertThat(version.getPermitNumber()).isEqualTo("ATD 10178/08/2021");
                assertThat(version.getValidFrom()).isEqualTo(LocalDateTime.of(2021, 8, 2, 0, 0));
                assertThat(version.getValidTo()).isEqualTo(LocalDateTime.of(2021, 8, 31, 0, 0));
                assertThat(version.getDayOfOperation()).isEqualTo("12345--");
                assertThat(version.getReferencePermitNumber()).isNull();
                assertThat(version.getId()).isNull();
                assertThat(version.getRegn()).isEqualTo("HL-51112|HL-51115|HL-51121");
            });
        }
    }

    @Test
    void mapsNonScheduleReferencesPerFlightAndBlockAtPermitLevel() throws Exception {
        var versions = FposPermitMapper.toPermits(FposPermitJson.parse("""
            {"pmtDet":{"nonSch":{"pmtNo":"N","fltLst":[
              {"operDateFr":"2026-11-01","dop":"1","relatePmt":"REF-1|REF-2","rteBreak":[{}]},
              {"operDateFr":"2026-11-02","dop":"2","relatePmt":"REF-3","rteBreak":[{}]}],
              "acftLst":[{"regNo":"HS-TXA","acftICAO":"A320"},{"regNo":"HS-TXB","acftICAO":"B777"}]}}}
            """));
        assertThat(versions).hasSize(2);
        assertThat(versions.get(0).getReferencePermitNumber()).isEqualTo("REF-1|REF-2");
        assertThat(versions.get(1).getReferencePermitNumber()).isEqualTo("REF-3");
        assertThat(versions.get(1).getDayOfOperation()).isEqualTo("-2-----");
        assertThat(versions.get(0).getRegn()).isEqualTo("HS-TXA|HS-TXB");
        assertThat(versions.get(0).getAircraftType()).isEqualTo("A320|B777");
        assertThat(versions.get(1).getValidFrom()).isEqualTo(LocalDateTime.of(2026, 11, 2, 0, 0));
        var block = FposPermitMapper.toPermits(FposPermitJson.parse("""
            {"pmtDet":{"block":{"pmtNo":"B","operDateFr":"2026-11-01",
              "operDateTo":"2026-11-30","relatePmt":"REF-B","blockAcftLst":[{"regNo":"HS-B1"},{"regNo":"HS-B2","acftICAO":"C172"}],"portLst":[{}]}}}
            """));
        assertThat(block).hasSize(1);
        assertThat(block.get(0).getReferencePermitNumber()).isEqualTo("REF-B");
        assertThat(block.get(0).getDayOfOperation()).isNull();
        assertThat(block.get(0).getRegn()).isEqualTo("HS-B1|HS-B2");
        assertThat(block.get(0).getAircraftType()).isEqualTo("|C172");
    }

    @Test
    void rejectsInvalidDatesAndMapsNoDetailToEmptyList() throws Exception {
        var response = FposPermitJson.parse("""
            {"pmtDet":{"sch":{"pmtNo":"S","fltLst":[{"operDateFr":"2026-02-30","rteBreak":[{}]}]}}}
            """);
        assertThatThrownBy(() -> FposPermitMapper.toPermits(response))
                .isInstanceOf(java.time.format.DateTimeParseException.class);
        assertThat(FposPermitMapper.toPermits(FposPermitJson.parse("{\"msg\":{}}"))).isEmpty();
    }
}
