package sf.sfis.ifimsconnect.service;

import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Pure planner: no DB, Redis, network or system clock dependencies. */
public final class DeviceCommandPlanner {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DeviceCommandPlanner.class);
    private DeviceCommandPlanner() {}
    public record Command(String sessionId, String type, String json) {}

    public static List<Command> plan(JsonNode settings, List<JsonNode> sessions, ObjectMapper mapper) {
        Map<String, JsonNode> devices = new TreeMap<>();
        for (JsonNode device : settings.path("devices"))
            devices.put(text(device, "dvname"), device);
        Set<String> online = new HashSet<>();
        for (JsonNode session : sessions) online.add(text(session, "dvname"));
        Map<String, List<JsonNode>> groups = new TreeMap<>();
        Map<String, Integer> offsets = new HashMap<>();
        for (var entry : devices.entrySet()) {
            if (!online.contains(entry.getKey())) continue;
            JsonNode d = entry.getValue();
            offsets.put(entry.getKey(), 0);
            if (!text(d, "gpname").isEmpty())
                groups.computeIfAbsent(text(d, "gpname"), key -> new ArrayList<>()).add(d);
        }
        for (List<JsonNode> group : groups.values()) {
            group.sort(Comparator.comparingInt((JsonNode d) -> d.path("gpno").asInt())
                    .thenComparing(d -> text(d, "dvname")));
            int offset = 0;
            for (JsonNode d : group) {
                offsets.put(text(d, "dvname"), offset);
                offset += Math.max(0, d.path("gprow").asInt());
            }
        }
        List<Command> commands = new ArrayList<>();
        for (JsonNode session : sessions) {
            String dvname = text(session, "dvname"), id = text(session, "sessionId");
            JsonNode device = devices.get(dvname);
            if (device == null || id.isEmpty()) continue;
            ObjectNode offset = mapper.createObjectNode().put("TYPE", "NEWOFFSETBYID")
                    .put("SESSIONID", id).put("VALUE", offsets.getOrDefault(dvname, 0));
            commands.add(new Command(id, "OFFSET", offset.toString()));
            String start = text(device, "blackStart"), end = text(device, "blackEnd");
            if (start.isEmpty() && end.isEmpty()) { start = "0000"; end = "0000"; }
            if (!validTime(start) || !validTime(end)) {
                log.warn("Invalid blackout schedule for {}; skipping its schedule", dvname);
                continue;
            }
            ObjectNode blackout = mapper.createObjectNode().put("TYPE", "BLACKOUTBYID")
                    .put("SESSIONID", id).put("BACK_STA", start).put("BACK_END", end)
                    .put("FILENAME", text(device, "blackImage"));
            commands.add(new Command(id, "BLACKOUT", blackout.toString()));
        }
        return commands;
    }

    private static boolean validTime(String s) {
        return s.matches("[0-9]{4}") && Integer.parseInt(s.substring(0, 2)) < 24
                && Integer.parseInt(s.substring(2)) < 60;
    }
    private static String text(JsonNode n, String key) { return n.path(key).asText("").trim(); }
}
