package sf.sfis.ifimsconnect.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.model.FidsPermitFlight;
import sf.sfis.ifimsconnect.model.FidsPermitVerFlt;
import sf.sfis.ifimsconnect.repository.FidsAfttabRepository;
import sf.sfis.ifimsconnect.utility.FposPermitJson;

/** Resolves operational flight IDs; no database writes. */
@Service
@RequiredArgsConstructor
@Slf4j
public class FidsPermitFlightService {
    private final FidsAfttabRepository repository;

    public List<FidsPermitFlight> match(FposPermitJson.Response response, List<FidsPermitVerFlt> versions) {
        List<FidsPermitFlight> result = new ArrayList<>();
        if (response.type() == FposPermitJson.Type.BLOCK || response.type() == FposPermitJson.Type.NO_DETAIL) return result;
        JsonNode flights = response.permit().path("fltLst");
        if (versions.size() != flights.size()) throw new IllegalArgumentException("Permit versions do not match flight count");
        for (int i = 0; i < flights.size(); i++) {
            JsonNode flight = flights.get(i);
            Set<BigDecimal> matched = new HashSet<>();
            if (response.type() == FposPermitJson.Type.NON_SCHEDULE) {
                for (JsonNode aircraft : response.permit().path("acftLst")) lookup(flight, aircraft, versions.get(i), matched, result);
            } else lookup(flight, flight, versions.get(i), matched, result);
        }
        return result;
    }

    private void lookup(JsonNode flight, JsonNode aircraft, FidsPermitVerFlt version,
            Set<BigDecimal> matched, List<FidsPermitFlight> result) {
        String fltn = value(flight, "fltNo");
        String alc2 = value(flight, "carrierIATA");
        String alc3 = value(flight, "carrierICAO");
        String[] types = value(aircraft, "acftICAO").split("\\|", -1);
        String[] registrations = value(aircraft, "regNo").split("\\|", -1);
        if (types.length != registrations.length && types.length != 1 && registrations.length != 1) {
            throw new IllegalArgumentException("Aircraft and registration counts do not match");
        }
        for (int i = 0; i < Math.max(types.length, registrations.length); i++) {
            String act5 = types[types.length == 1 ? 0 : i].trim();
            String regn = registrations[registrations.length == 1 ? 0 : i].replace("-", "").trim();
            if (fltn.isBlank() || alc2.isBlank() || alc3.isBlank() || act5.isBlank() || regn.isBlank()) {
                log.warn("FPOS AFTTAB lookup skipped: incomplete criteria for fltID={}", flight.path("fltID").asText());
                continue;
            }
            for (var afttab : repository.findPermitFlights(fltn, alc2, alc3, act5, regn)) {
                if (afttab.getUrno() == null || !matched.add(afttab.getUrno())) continue;
                FidsPermitFlight link = new FidsPermitFlight();
                link.setFlightId(afttab.getUrno());
                link.setPermitNumber(version.getPermitNumber());
                link.setFidsPermitVerFlt(version);
                result.add(link);
            }
        }
    }

    private static String value(JsonNode node, String field) {
        return node.path(field).asText("").trim();
    }
}
