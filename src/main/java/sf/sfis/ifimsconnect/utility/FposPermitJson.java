package sf.sfis.ifimsconnect.utility;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Parses the ICD envelope without mapping to database entities. Unknown fields are retained. */
public final class FposPermitJson {
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public enum Type { SCHEDULE, NON_SCHEDULE, BLOCK, NO_DETAIL }

    public record Response(Type type, ObjectNode root, ObjectNode permit) { }

    private FposPermitJson() { }

    public static Response parse(String body) throws JsonProcessingException {
        if (body == null || body.isBlank()) throw new IllegalArgumentException("FPOS JSON is empty");
        JsonNode parsed = JSON.readTree(body);
        if (parsed == null || !parsed.isObject()) throw new IllegalArgumentException("FPOS response must be an object");
        JsonNode envelope = parsed.has("schPmtDetRes") ? parsed.get("schPmtDetRes") : parsed;
        if (!envelope.isObject()) throw new IllegalArgumentException("schPmtDetRes must be an object");
        ObjectNode root = (ObjectNode) envelope;
        JsonNode details = root.path("pmtDet");
        if (details.isMissingNode() || details.isNull()) {
            if (!root.path("msg").isObject()) throw new IllegalArgumentException("FPOS response requires pmtDet or msg");
            return new Response(Type.NO_DETAIL, root, JSON.createObjectNode());
        }
        if (!details.isObject()) throw new IllegalArgumentException("pmtDet must be an object");
        String selected = null;
        for (String key : new String[]{"sch", "nonSch", "block"}) {
            if (details.hasNonNull(key)) {
                if (selected != null) throw new IllegalArgumentException("FPOS response contains multiple permit types");
                selected = key;
            }
        }
        if (selected == null || !details.path(selected).isObject()) {
            throw new IllegalArgumentException("pmtDet requires one of sch, nonSch or block");
        }
        ObjectNode permit = (ObjectNode) details.get(selected);
        if (permit.path("pmtNo").asText().isBlank()) throw new IllegalArgumentException("Permit number is missing");
        Type type = switch (selected) {
            case "sch" -> Type.SCHEDULE;
            case "nonSch" -> Type.NON_SCHEDULE;
            default -> Type.BLOCK;
        };
        list(permit, "grdHandlingLst", false);
        remarks(permit, "condition", "conditionLst");
        remarks(permit, "note", "noteLst");
        if (type == Type.BLOCK) {
            for (JsonNode aircraft : list(permit, "blockAcftLst", true)) aircraft((ObjectNode) aircraft);
            list(permit, "portLst", true);
        } else {
            for (JsonNode item : list(permit, "fltLst", true)) {
                ObjectNode flight = (ObjectNode) item;
                aircraft(flight);
                alias(flight, "refFltID", "RefFltID");
                for (JsonNode itemLeg : list(flight, "rteBreak", true)) {
                    ObjectNode leg = (ObjectNode) itemLeg;
                    time(leg, "etdUTC");
                    time(leg, "etaUTC");
                }
            }
            for (JsonNode aircraft : list(permit, "acftLst", type == Type.NON_SCHEDULE)) aircraft((ObjectNode) aircraft);
        }
        return new Response(type, root, permit);
    }

    private static ArrayNode list(ObjectNode owner, String key, boolean required) {
        JsonNode value = owner.get(key);
        ArrayNode result;
        if (value == null || value.isNull()) result = JSON.createArrayNode();
        else if (value.isObject()) result = JSON.createArrayNode().add(value);
        else if (value.isArray()) result = (ArrayNode) value;
        else throw new IllegalArgumentException(key + " must be an object or array");
        if (required && result.isEmpty()) throw new IllegalArgumentException(key + " requires at least one entry");
        for (JsonNode entry : result) {
            if (!entry.isObject()) throw new IllegalArgumentException(key + " entries must be objects");
        }
        owner.set(key, result);
        return result;
    }

    private static void alias(ObjectNode node, String canonical, String alternative) {
        if (!node.hasNonNull(canonical) && node.hasNonNull(alternative)) node.set(canonical, node.get(alternative));
    }

    private static void aircraft(ObjectNode node) {
        alias(node, "acftICAO", "aftICAO");
        alias(node, "acftModel", "AcftModel");
    }

    private static void remarks(ObjectNode permit, String field, String listField) {
        JsonNode original = permit.get(listField);
        if (original == null || original.isNull()) {
            ArrayNode values = JSON.createArrayNode();
            if (permit.hasNonNull(field)) values.add(JSON.createObjectNode().set(field, permit.get(field)));
            permit.set(listField, values);
        }
        list(permit, listField, false);
    }

    private static void time(ObjectNode leg, String field) {
        if (!leg.hasNonNull(field)) return;
        String value = leg.get(field).asText();
        if (!value.matches("(?:[01][0-9]|2[0-3]):?[0-5][0-9]")) {
            throw new IllegalArgumentException(field + " must be HHmm or HH:mm");
        }
        leg.put(field, value.replace(":", ""));
    }
}
