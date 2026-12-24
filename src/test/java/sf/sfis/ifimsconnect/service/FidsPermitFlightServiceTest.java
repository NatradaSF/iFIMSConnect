package sf.sfis.ifimsconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.repository.FidsAfttabRepository;
import sf.sfis.ifimsconnect.utility.FposPermitJson;
import sf.sfis.ifimsconnect.utility.FposPermitMapper;

class FidsPermitFlightServiceTest {
    @Test
    void matchesOnlyCorrectRouteDateTimeAndAircraftAndDeduplicatesUrno() throws Exception {
        var response = FposPermitJson.parse("""
            {"pmtDet":{"sch":{"pmtNo":"P1","fltLst":[{"fltID":"1","fltNo":"123","carrierIATA":"TG",
              "carrierICAO":"THA","operDateFr":"2026-12-17","operDateTo":"2026-12-17","dop":"4",
              "acftICAO":"A320|B777","regNo":"HS-TXA|HS-TXB","rteBreak":[
                {"depIATA":"BKK","arrIATA":"HDY","etdUTC":"20:00","etdNextday":"0","etaUTC":"21:00","etaNextday":"0"}]}]}}}
            """);
        var version = FposPermitMapper.toPermits(response).get(0);
        var source = response.permit().path("fltLst").get(0);
        var repo = mock(FidsAfttabRepository.class);
        var first = flight(100, "20261217200000", "HDY", "A320", "HSTXA");
        var second = flight(200, "20261217200000", "HDY", "B777", "HSTXB");
        when(repo.findPermitFlights("123", "TG", "THA", "20261217000000", "20261218000000"))
                .thenReturn(List.of(first, first, second, flight(300, "20261218200000", "HDY", "A320", "HSTXA"),
                    flight(400, "20261217200000", "SIN", "A320", "HSTXA"),
                    flight(500, "20261217200000", "HDY", "A320", "HSTXB"),
                    flight(600, "20261217210000", "HDY", "A320", "HSTXA")));
        var links = new FidsPermitFlightService(repo).match(version,
                FposPermitMapper.toRoutes(source, version));
        assertThat(links).extracting(link -> link.getFlightId()).containsExactly(new BigDecimal("100"), new BigDecimal("200"));
        assertThat(links).allSatisfy(link -> {
            assertThat(link.getFidsPermit().getPermitNumber()).isEqualTo("P1");
            assertThat(link.getFidsPermit()).isSameAs(version);
            assertThat(link.getPermitDate()).isEqualTo(LocalDateTime.of(2026, 12, 18, 0, 0));
        });
    }

    @Test
    void doesNotSearchWithIncompleteCriteriaOrInventUnmatchedLinks() throws Exception {
        var response = FposPermitJson.parse("""
            {"pmtDet":{"nonSch":{"pmtNo":"N","fltLst":[{"rteBreak":[{}]}],
              "acftLst":[{"acftICAO":"A320","regNo":"HS-TXA"}]}}}
            """);
        var repo = mock(FidsAfttabRepository.class);
        var version = FposPermitMapper.toPermits(response).get(0);
        var source = response.permit().path("fltLst").get(0);
        assertThat(new FidsPermitFlightService(repo).match(version,
                FposPermitMapper.toRoutes(source, version))).isEmpty();
        verifyNoInteractions(repo);
    }

    @Test
    void ignoresGateStandAndActualTimeChangesButDetectsPermitCriteriaChanges() {
        var previous = flight(100, "20261217200000", "HDY", "A320", "HSTXA");
        var update = flight(100, "20261217200000", "HDY", "A320", "HS-TXA");
        update.setGtd1("A1");
        update.setPstd("101");
        update.setAtot("20261217213000");
        assertThat(FidsAfttabService.permitChanged(previous, update)).isFalse();
        assertThat(FidsAfttabService.permitChanged(null, update)).isTrue();
        update.setSobt("20261217210000");
        assertThat(FidsAfttabService.permitChanged(previous, update)).isTrue();
        update.setSobt(previous.getSobt());
        update.setRegn("HSTXB");
        assertThat(FidsAfttabService.permitChanged(previous, update)).isTrue();
        update.setRegn(previous.getRegn());
        update.setDes3("SIN");
        assertThat(FidsAfttabService.permitChanged(previous, update)).isTrue();
    }

    private static FidsAfttab flight(long urn, String sobt, String destination, String type, String registration) {
        FidsAfttab flight = new FidsAfttab();
        flight.setUrno(BigDecimal.valueOf(urn));
        flight.setFltn("123");
        flight.setAlc3("THA");
        flight.setAlc2("TG");
        flight.setAdid("D");
        flight.setHopo("BKK");
        flight.setDes3(destination);
        flight.setSobt(sobt);
        flight.setAct5(type);
        flight.setRegn(registration);
        return flight;
    }
}
