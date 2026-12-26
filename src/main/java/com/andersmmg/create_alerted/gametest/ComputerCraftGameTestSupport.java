package com.andersmmg.create_alerted.gametest;

import com.andersmmg.create_alerted.CreateAlerted;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.computer.blocks.ComputerBlockEntity;
import dan200.computercraft.shared.computer.core.ServerComputer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.util.Set;

final class ComputerCraftGameTestSupport {
    private static final BlockPos SUPPORT = new BlockPos(1, 0, 1);
    private static final BlockPos ALARM = new BlockPos(1, 1, 1);
    private static final BlockPos COMPUTER = new BlockPos(2, 1, 1);
    private static final String STARTUP_FILE = "startup.lua";
    private static final String RESULT_FILE = "alarm_test_result.txt";
    private static final int POLL_INTERVAL = 5;
    private static final int MAX_POLLS = 1200;

    private static final String FIND_ALARM = """
        local name = findAlarm()
        check("alarm peripheral found", name ~= nil)
        if not name then return end
        local alarm = peripheral.wrap(name)
        """;

    private ComputerCraftGameTestSupport() {
    }

    static void testAlarmControl(GameTestHelper helper) {
        runLuaTest(helper, "alarm control", """
            %s
            check("peripheral type is alarm", peripheral.hasType(name, "alarm"))
            local methods = {
                "setAlarm", "isAlarmOn", "isOverridden", "release",
                "getColor", "setColor", "listColors",
                "getType", "setType", "listTypes",
                "getVisual", "setVisual", "listVisuals",
            }
            for _, method in ipairs(methods) do
                check("method exists: " .. method, type(alarm[method]) == "function")
            end
            check("alarm starts off", alarm.isAlarmOn() == false)
            check("alarm starts not overridden", alarm.isOverridden() == false)
            check("setAlarm(true) returns true", alarm.setAlarm(true) == true)
            check("alarm is on after setAlarm(true)", alarm.isAlarmOn() == true)
            check("alarm is overridden after setAlarm(true)", alarm.isOverridden() == true)
            check("setAlarm(false) returns true", alarm.setAlarm(false) == true)
            check("alarm is off after setAlarm(false)", alarm.isAlarmOn() == false)
            check("alarm is still overridden after setAlarm(false)", alarm.isOverridden() == true)
            check("release() returns true", alarm.release() == true)
            check("alarm is not overridden after release", alarm.isOverridden() == false)
            """.formatted(FIND_ALARM));
    }

    static void testSoundTypes(GameTestHelper helper) {
        runLuaTest(helper, "sound types", """
            %s
            local initial = alarm.getType()
            local types = alarm.listTypes()
            check("listTypes returns a table", type(types) == "table")
            check("listTypes is not empty", type(types) == "table" and #types > 0)
            local seen = {}
            for _, entry in ipairs(types or {}) do
                check("type entry id is a string", type(entry.id) == "string")
                if type(entry.id) == "string" then
                    seen[entry.id] = true
                    if entry.sound ~= nil then
                        check("sound is a string for " .. entry.id, type(entry.sound) == "string")
                    end
                    if entry.interval ~= nil then
                        check("interval is a number for " .. entry.id, type(entry.interval) == "number")
                    end
                    local ok = alarm.setType(entry.id)
                    check("setType full id " .. entry.id, ok == true and alarm.getType() == entry.id, alarm.getType())
                    local short = entry.id:match(":(.+)$") or entry.id
                    ok = alarm.setType(short)
                    check("setType short name " .. short, ok == true and alarm.getType() == entry.id, alarm.getType())
                end
            end
            check("create_alerted:basic is listed", seen["create_alerted:basic"] == true)
            check("initial type is listed", seen[initial] == true)
            expectError("setType rejects unknown type", alarm.setType, "definitely_not_a_type")
            """.formatted(FIND_ALARM));
    }

    static void testColors(GameTestHelper helper) {
        runLuaTest(helper, "colors", """
            %s
            local colors = alarm.listColors()
            check("listColors returns a table", type(colors) == "table")
            check("listColors returns 16 entries", type(colors) == "table" and #colors == 16)
            local map = {}
            for _, entry in ipairs(colors or {}) do
                check("color entry has name and number", type(entry.name) == "string" and type(entry.color) == "number")
                if type(entry.name) == "string" then map[entry.name] = entry.color end
            end
            for _, dye in ipairs({ "red", "light_blue", "black" }) do
                check("listColors has " .. dye, map[dye] ~= nil)
                local ok = alarm.setColor(dye)
                check("setColor name " .. dye, ok == true and alarm.getColor() == map[dye], alarm.getColor())
            end
            check("setColor number 0x123456", alarm.setColor(0x123456) == true and alarm.getColor() == 0x123456, alarm.getColor())
            check("setColor number 0", alarm.setColor(0) == true and alarm.getColor() == 0, alarm.getColor())
            check("setColor number 0xFFFFFF", alarm.setColor(0xFFFFFF) == true and alarm.getColor() == 0xFFFFFF, alarm.getColor())
            for _, bad in ipairs({ 0x1000000, -1, 1.5, "not_a_color" }) do
                expectError("setColor rejects " .. tostring(bad), alarm.setColor, bad)
            end
            """.formatted(FIND_ALARM));
    }

    static void testVisuals(GameTestHelper helper) {
        runLuaTest(helper, "visuals", """
            %s
            local visuals = alarm.listVisuals()
            check("listVisuals returns a table", type(visuals) == "table")
            check("listVisuals returns 3 values", type(visuals) == "table" and #visuals == 3)
            local seen = {}
            for _, visual in ipairs(visuals or {}) do
                seen[visual] = true
                local ok = alarm.setVisual(visual)
                check("setVisual short name " .. tostring(visual), ok == true and alarm.getVisual() == visual, alarm.getVisual())
                ok = alarm.setVisual("create_alerted:" .. tostring(visual))
                check("setVisual full id " .. tostring(visual), ok == true and alarm.getVisual() == visual, alarm.getVisual())
            end
            for _, expected in ipairs({ "spin", "blink", "flashing" }) do
                check("listVisuals contains " .. expected, seen[expected] == true)
            end
            expectError("setVisual rejects unknown animation", alarm.setVisual, "wobble")
            """.formatted(FIND_ALARM));
    }

    private static void runLuaTest(GameTestHelper helper, String name, String body) {
        helper.setBlock(SUPPORT, Blocks.STONE.defaultBlockState());
        helper.setBlock(ALARM, CreateAlerted.ALARM_BLOCK.get().defaultBlockState());
        helper.setBlock(COMPUTER, ModRegistry.Blocks.COMPUTER_NORMAL.get().defaultBlockState());
        ComputerBlockEntity computerBe = helper.getBlockEntity(COMPUTER);
        ServerComputer computer = computerBe.createServerComputer();
        WritableMount mount = computer.createRootMount();
        try {
            writeFile(mount, STARTUP_FILE, luaHarness(body));
        } catch (IOException e) {
            helper.fail("Could not write " + STARTUP_FILE + ": " + e);
            return;
        }
        computer.turnOn();
        poll(helper, computer, mount, name, 0);
    }

    private static void poll(GameTestHelper helper, ServerComputer computer, WritableMount mount, String name, int attempt) {
        helper.runAfterDelay(POLL_INTERVAL, () -> {
            String result = null;
            String error = null;
            try {
                if (mount.exists(RESULT_FILE)) {
                    String text = readFile(mount, RESULT_FILE);
                    if (text.contains("RESULT ")) result = text;
                }
            } catch (IOException e) {
                error = "Could not read " + RESULT_FILE + ": " + e;
            }
            if (error != null) {
                computer.shutdown();
                helper.fail("Lua test '" + name + "' failed: " + error);
                return;
            }
            if (result != null) {
                computer.shutdown();
                if (resultFailed(result)) {
                    helper.fail("Lua test '" + name + "' failed:\n" + result);
                } else {
                    helper.succeed();
                }
                return;
            }
            if (attempt >= MAX_POLLS) {
                computer.shutdown();
                helper.fail("Timed out waiting for Lua test '" + name + "' (computer on: " + computer.isOn() + ")");
                return;
            }
            poll(helper, computer, mount, name, attempt + 1);
        });
    }

    private static String luaHarness(String body) {
        return """
            local log = {}
            local passed, failed = 0, 0
            local function record(line)
                log[#log + 1] = line
                print(line)
            end
            local function check(name, ok, detail)
                if ok then
                    passed = passed + 1
                    record("[PASS] " .. name)
                else
                    failed = failed + 1
                    record("[FAIL] " .. name .. (detail ~= nil and (" - " .. tostring(detail)) or ""))
                end
            end
            local function expectError(name, fn, ...)
                local ok = pcall(fn, ...)
                check(name, not ok, ok and "no error" or nil)
            end
            local function findAlarm()
                for _, peripheralName in ipairs(peripheral.getNames()) do
                    if peripheral.hasType(peripheralName, "alarm") then return peripheralName end
                end
            end
            local ok, err = pcall(function()
            __BODY__
            end)
            if not ok then
                failed = failed + 1
                record("[FAIL] runtime error: " .. tostring(err))
            end
            record(string.format("RESULT %d %d", passed, failed))
            local file = fs.open("/alarm_test_result.txt", "w")
            file.write(table.concat(log, "\\n") .. "\\n")
            file.close()
            """.replace("__BODY__", body);
    }

    private static boolean resultFailed(String result) {
        boolean foundResult = false;
        for (String line : result.split("\\n")) {
            if (!line.startsWith("RESULT ")) continue;
            foundResult = true;
            String[] parts = line.substring("RESULT ".length()).trim().split("\\s+");
            if (parts.length != 2) return true;
            try {
                int passed = Integer.parseInt(parts[0]);
                int failed = Integer.parseInt(parts[1]);
                if (passed <= 0 || failed != 0) return true;
            } catch (NumberFormatException e) {
                return true;
            }
        }
        return !foundResult || result.contains("[FAIL]");
    }

    private static void writeFile(WritableMount mount, String path, String content) throws IOException {
        try (SeekableByteChannel channel = mount.openFile(path, Set.of(
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING))) {
            channel.write(ByteBuffer.wrap(content.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private static String readFile(WritableMount mount, String path) throws IOException {
        try (SeekableByteChannel channel = mount.openForRead(path)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ByteBuffer buffer = ByteBuffer.allocate(1024);
            while (channel.read(buffer) > 0) {
                buffer.flip();
                out.write(buffer.array(), 0, buffer.limit());
                buffer.clear();
            }
            return out.toString(StandardCharsets.UTF_8);
        }
    }
}
