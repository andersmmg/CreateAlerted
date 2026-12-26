package com.andersmmg.create_alerted.gametest;

import com.andersmmg.create_alerted.CreateAlerted;
import com.andersmmg.create_alerted.block.AlarmBlock;
import com.andersmmg.create_alerted.block.AlarmBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder(CreateAlerted.MODID)
@PrefixGameTestTemplate(false)
public class AlarmGameTests {
    private static final Logger LOGGER = LoggerFactory.getLogger("create_alerted_gametest");
    private static final BlockPos SUPPORT = new BlockPos(1, 0, 1);
    private static final BlockPos ALARM = new BlockPos(1, 1, 1);
    private static final BlockPos REDSTONE = new BlockPos(0, 1, 1);

    private static AlarmBlockEntity placeAlarm(GameTestHelper helper) {
        helper.setBlock(SUPPORT, Blocks.STONE.defaultBlockState());
        helper.setBlock(ALARM, CreateAlerted.ALARM_BLOCK.get().defaultBlockState());
        return helper.getBlockEntity(ALARM);
    }

    private static boolean isPowered(AlarmBlockEntity be) {
        return be.getBlockState().getValue(AlarmBlock.POWERED);
    }

    @GameTest(template = "empty")
    public static void overrideControlsPoweredState(GameTestHelper helper) {
        AlarmBlockEntity be = placeAlarm(helper);
        helper.assertFalse(isPowered(be), "alarm should start off");
        be.setAlarmOverride(true);
        helper.assertTrue(isPowered(be), "override true should power the alarm");
        be.setAlarmOverride(false);
        helper.assertFalse(isPowered(be), "override false should unpower the alarm");
        be.setAlarmOverride(null);
        helper.assertFalse(isPowered(be), "released alarm should follow redstone (off)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overrideBeatsRedstone(GameTestHelper helper) {
        AlarmBlockEntity be = placeAlarm(helper);
        helper.setBlock(REDSTONE, Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(isPowered(be), "redstone block should power the alarm");
        be.setAlarmOverride(false);
        helper.assertFalse(isPowered(be), "override false should beat redstone");
        be.setAlarmOverride(true);
        helper.assertTrue(isPowered(be), "override true should keep the alarm on");
        be.setAlarmOverride(null);
        helper.assertTrue(isPowered(be), "release should return to redstone control (on)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overrideIsNotSaved(GameTestHelper helper) {
        AlarmBlockEntity be = placeAlarm(helper);
        be.setAlarmOverride(true);
        helper.assertTrue(isPowered(be), "override true should power the alarm");
        helper.destroyBlock(ALARM);
        helper.setBlock(ALARM, CreateAlerted.ALARM_BLOCK.get().defaultBlockState());
        AlarmBlockEntity replaced = helper.getBlockEntity(ALARM);
        helper.assertTrue(replaced != be, "breaking the block should create a new alarm entity");
        helper.assertTrue(replaced.getAlarmOverride() == null, "override should not survive a block break");
        helper.assertFalse(isPowered(replaced), "new alarm should be off");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void computerCraftAlarmControl(GameTestHelper helper) {
        if (skipWithoutComputerCraft(helper)) return;
        ComputerCraftGameTestSupport.testAlarmControl(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void computerCraftSoundTypes(GameTestHelper helper) {
        if (skipWithoutComputerCraft(helper)) return;
        ComputerCraftGameTestSupport.testSoundTypes(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void computerCraftColors(GameTestHelper helper) {
        if (skipWithoutComputerCraft(helper)) return;
        ComputerCraftGameTestSupport.testColors(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void computerCraftVisuals(GameTestHelper helper) {
        if (skipWithoutComputerCraft(helper)) return;
        ComputerCraftGameTestSupport.testVisuals(helper);
    }

    private static boolean skipWithoutComputerCraft(GameTestHelper helper) {
        if (ModList.get().isLoaded("computercraft")) return false;
        LOGGER.info("Skipping ComputerCraft gametest: computercraft is not loaded");
        helper.succeed();
        return true;
    }
}
