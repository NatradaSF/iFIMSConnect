package sf.sfis.ifimsconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.repository.FidsAfttabRepository;
import sf.sfis.ifimsconnect.utility.FposPermitJson;
import sf.sfis.ifimsconnect.utility.FposPermitMapper;

class FidsPermitFlightServiceTest {
    @Test
    void matchesPairedAircraftNormalizesRegistrationAndLinksAllDistinctUrnos() throws Exception {
        var response = FposPermitJson.parse("""
            {"pmtDet":{"sch":{"pmtNo":"P1","fltLst":[{"fltNo":"123","carrierIATA":"TG",
              "carrierICAO":"THA","acftICAO":"A320|B777","regNo":"HS-TXA|HS-TXB","rteBreak":[{}]}]}}}
            """);
        var versions = FposPermitMapper.toPermitVersions(response);
        var repo = mock(FidsAfttabRepository.class);
        FidsAfttab first = new FidsAfttab(); first.setUrno(new BigDecimal("100"));
        FidsAfttab second = new FidsAfttab(); second.setUrno(new BigDecimal("200"));
        when(repo.findPermitFlights("123", "TG", "THA", "A320", "HSTXA")).thenReturn(List.of(first));
        when(repo.findPermitFlights("123", "TG", "THA", "B777", "HSTXB")).thenReturn(List.of(first, second));
        var links = new FidsPermitFlightService(repo).match(response, versions);
        assertThat(links).extracting(link -> link.getFlightId()).containsExactly(new BigDecimal("100"), new BigDecimal("200"));
        assertThat(links).allSatisfy(link -> {
            assertThat(link.getPermitNumber()).isEqualTo("P1");
            assertThat(link.getFidsPermitVerFlt()).isSameAs(versions.get(0));
            assertThat(link.getId()).isNull();
        });
        verify(repo).findPermitFlights("123", "TG", "THA", "A320", "HSTXA");
        verify(repo).findPermitFlights("123", "TG", "THA", "B777", "HSTXB");
        verifyNoMoreInteractions(repo);
    }

    @Test
    void doesNotSearchWithIncompleteCriteriaOrCreateUnmatchedLinks() throws Exception {
        var response = FposPermitJson.parse("""
            {"pmtDet":{"nonSch":{"pmtNo":"N","fltLst":[{"rteBreak":[{}]}],
              "acftLst":[{"acftICAO":"A320","regNo":"HS-TXA"}]}}}
            """);
        var repo = mock(FidsAfttabRepository.class);
        assertThat(new FidsPermitFlightService(repo).match(response, FposPermitMapper.toPermitVersions(response))).isEmpty();
        verifyNoInteractions(repo);
    }
}
