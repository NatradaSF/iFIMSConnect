package sf.sfis.ifimsconnect.service;

import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class DeviceCommandPlannerTest {
    private final ObjectMapper mapper = new ObjectMapper();
    @Test void offsetsFollowGroupOrderAndExcludeOfflineDevices() throws Exception {
        var settings = mapper.readTree("""
          {"devices":[
            {"dvname":"A","gpname":"G","gpno":1,"gprow":20},
            {"dvname":"OFFLINE","gpname":"G","gpno":2,"gprow":100},
            {"dvname":"B","gpname":"G","gpno":3,"gprow":15},
            {"dvname":"C","gpname":"OTHER","gpno":1,"gprow":10}]}
          """);
        var sessions = List.of(
            mapper.readTree("{\"dvname\":\"B\",\"sessionId\":\"b\"}"),
            mapper.readTree("{\"dvname\":\"A\",\"sessionId\":\"a\"}"),
            mapper.readTree("{\"dvname\":\"A\",\"sessionId\":\"a2\"}"),
            mapper.readTree("{\"dvname\":\"C\",\"sessionId\":\"c\"}"));
        var commands = DeviceCommandPlanner.plan(settings, sessions, mapper);
        assertThat(commands).hasSize(8);
        assertThat(mapper.readTree(commands.get(0).json()).path("VALUE").asInt()).isEqualTo(20);
        assertThat(mapper.readTree(commands.get(2).json()).path("VALUE").asInt()).isZero();
        assertThat(mapper.readTree(commands.get(4).json()).path("VALUE").asInt()).isZero();
        assertThat(mapper.readTree(commands.get(6).json()).path("VALUE").asInt()).isZero();
    }
    @Test void scheduleUsesNewClientFieldsAndClearsMissingSchedule() throws Exception {
        var sessions = List.of(mapper.readTree("{\"dvname\":\"A\",\"sessionId\":\"new\"}"));
        var settings = mapper.readTree("""
          {"devices":[{"dvname":"A","blackStart":"2300","blackEnd":"0500","blackImage":"night.png"}]}
          """);
        var schedule = mapper.readTree(DeviceCommandPlanner.plan(settings, sessions, mapper).get(1).json());
        assertThat(schedule.path("BACK_STA").asText()).isEqualTo("2300");
        assertThat(schedule.path("BACK_END").asText()).isEqualTo("0500");
        assertThat(schedule.path("FILENAME").asText()).isEqualTo("night.png");
        assertThat(schedule.has("IMAGE")).isFalse();
        settings = mapper.readTree("{\"devices\":[{\"dvname\":\"A\"}]}");
        schedule = mapper.readTree(DeviceCommandPlanner.plan(settings, sessions, mapper).get(1).json());
        assertThat(schedule.path("BACK_STA").asText()).isEqualTo("0000");
        assertThat(schedule.path("BACK_END").asText()).isEqualTo("0000");
    }
    @Test void deletedDevicesDoNotReceiveCommandsAndInvalidSchedulesDoNotBlockOffsets() throws Exception {
        var sessions = List.of(mapper.readTree("{\"dvname\":\"A\",\"sessionId\":\"a\"}"));
        assertThat(DeviceCommandPlanner.plan(mapper.readTree("{\"devices\":[]}"), sessions, mapper)).isEmpty();
        var bad = mapper.readTree("{\"devices\":[{\"dvname\":\"A\",\"blackStart\":\"2500\",\"blackEnd\":\"0500\"}]}");
        assertThat(DeviceCommandPlanner.plan(bad, sessions, mapper)).extracting(DeviceCommandPlanner.Command::type).containsExactly("OFFSET");
    }
}
