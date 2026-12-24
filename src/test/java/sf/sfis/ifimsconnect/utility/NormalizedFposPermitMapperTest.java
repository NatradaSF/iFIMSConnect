package sf.sfis.ifimsconnect.utility;
import static org.assertj.core.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
class NormalizedFposPermitMapperTest {
    @SuppressWarnings("unchecked") static List<Map<String,Object>> list(Map<String,Object> doc,String key){return (List<Map<String,Object>>)doc.get(key);}
    @Test void realScheduledResponseBecomesOneHeaderFourOperationsAndTwelveScopedAircraft() throws Exception {
        try(var input=getClass().getResourceAsStream("/SearchPermitDetail_RES.json")){
            var doc=NormalizedFposPermitMapper.document(FposPermitJson.parse(new String(input.readAllBytes(),StandardCharsets.UTF_8)));
            assertThat(doc.get("permitNumber")).isEqualTo("ATD 10178/08/2021");
            assertThat(doc).doesNotContainKeys("operatorName","operatorIcao","operatorIata","billAddress");
            assertThat(list(doc,"operations").get(0).get("carrierIcao")).isEqualTo("BTS");
            assertThat(list(doc,"operations")).hasSize(4);
            assertThat(list(doc,"aircraft")).hasSize(12);
            assertThat(list(doc,"aircraft").get(0)).containsEntry("registration","HL51112");
            assertThat(list(doc,"aircraft")).allSatisfy(a->{assertThat(a.get("operationId")).isNotNull();assertThat(a.get("mtow")).isEqualTo("83100");});
            assertThat(doc).doesNotContainKeys("header","resDateTime","schPmtDetRes","rawJson","handling");
        }
    }
    @Test void nonScheduledAircraftArePermitScopedAndFlightNumberCanBeAbsent() throws Exception {
        var doc=NormalizedFposPermitMapper.document(FposPermitJson.parse("""
            {"pmtDet":{"nonSch":{"pmtNo":"N","fltLst":[{"fltID":"F1","operDateFr":"2026-12-01","operDateTo":"2026-12-31","dop":"1,3,5","rteBreak":[{"depIATA":"BKK","arrIATA":"KMG"}]}],
            "acftLst":[{"acfID":"A1","regNo":"HS-AAA","acftICAO":"C680","mtow":"13971","acfRefAction":"R","refAcfID":"A0"},{"acfID":"A2","regNo":"HS-BBB","acftICAO":"GLF6","mtow":"45178"}],"reqType":"New"}}}
            """));
        assertThat(list(doc,"operations").get(0).get("flightNumber")).isEqualTo("");
        assertThat(list(doc,"aircraft")).hasSize(2).allSatisfy(a->assertThat(a.get("operationId")).isEqualTo(""));
        assertThat(list(doc,"aircraft").get(0).get("referenceAircraftId")).isEqualTo("A0");
        assertThat(list(doc,"aircraft").get(0)).containsEntry("registration","HSAAA");
        assertThat(doc.get("requestType")).isEqualTo("New");
    }
    @Test void blockPreservesUncodedLocationAndAircraftOwnerWithoutAnOperation() throws Exception {
        var doc=NormalizedFposPermitMapper.document(FposPermitJson.parse("""
            {"pmtDet":{"block":{"pmtNo":"B","operDateFr":"2026-12-01","operDateTo":"2026-12-31",
            "blockAcftLst":[{"acfID":"B1","regNo":"HS-B1","AcftModel":"PC-6","owner":"Owner","mtow":"3000"}],
            "portLst":[{"portName":"Uncoded site","lat":"13-46-00.00-N","lon":"102-19-00.00-E","portType":"Private"}]}}}
            """));
        assertThat(list(doc,"operations")).isEmpty();
        assertThat(list(doc,"aircraft").get(0)).containsEntry("registration","HSB1");
        assertThat(list(doc,"locations").get(0)).containsEntry("name","Uncoded site").containsEntry("icao","");
        assertThat(list(doc,"aircraft").get(0)).containsEntry("model","PC-6").containsEntry("owner","Owner");
    }
    @Test void malformedParallelAircraftListsAreNotGuessed() throws Exception {
        var response=FposPermitJson.parse("""
            {"pmtDet":{"sch":{"pmtNo":"S","fltLst":[{"fltID":"F","regNo":"A|B|C","acftICAO":"X|Y","rteBreak":[{}]}]}}}
            """);
        assertThatThrownBy(()->NormalizedFposPermitMapper.document(response)).isInstanceOf(IllegalArgumentException.class);
    }
}
