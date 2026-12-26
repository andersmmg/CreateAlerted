package com.andersmmg.create_alerted.debug;

import com.andersmmg.create_alerted.CreateAlerted;
import com.andersmmg.create_alerted.block.AlarmBlockEntity;
import com.andersmmg.create_alerted.block.AlarmVisualType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VisualDebugCommand {
    private static final Logger LOGGER = LoggerFactory.getLogger("CreateAlerted/VisualDebug");

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("alerteddbg")
                .then(Commands.literal("place")
                        .executes(ctx -> {
                            if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                var level = ctx.getSource().getLevel();
                                BlockPos pos = player.blockPosition().above(3);
                                BlockState state = CreateAlerted.ALARM_BLOCK.get().defaultBlockState();
                                level.setBlock(pos, state, 3);
                                LOGGER.info("CMD: placed alarm at {}", pos);
                                if (level.getBlockEntity(pos) instanceof AlarmBlockEntity be) {
                                    LOGGER.info("CMD: BE visual before set = {}", be.getVisualId());
                                    be.setVisualId(AlarmVisualType.BLINK.id());
                                    LOGGER.info("CMD: BE visual after set = {}", be.getVisualId());
                                }
                            }
                            return 1;
                        }))
                .then(Commands.literal("visual")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .executes(ctx -> {
                                            BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                                            String type = StringArgumentType.getString(ctx, "type");
                                            var level = ctx.getSource().getLevel();
                                            if (level.getBlockEntity(pos) instanceof AlarmBlockEntity be) {
                                                AlarmVisualType visual = switch (type) {
                                                    case "blink" -> AlarmVisualType.BLINK;
                                                    case "flashing" -> AlarmVisualType.FLASHING;
                                                    default -> AlarmVisualType.SPIN;
                                                };
                                                LOGGER.info("CMD: setting visual at {} to {} (current: {})", pos, visual.id(), be.getVisualId());
                                                be.setVisualId(visual.id());
                                                LOGGER.info("CMD: after set, visual = {}", be.getVisualId());
                                            } else {
                                                LOGGER.info("CMD: no alarm BE at {}", pos);
                                            }
                                            return 1;
                                        }))));
    }
}
