package com.andersmmg.create_alerted.integration.computercraft;

import com.andersmmg.create_alerted.CreateAlerted;
import com.andersmmg.create_alerted.block.AlarmBlock;
import com.andersmmg.create_alerted.block.AlarmBlockEntity;
import com.andersmmg.create_alerted.block.AlarmType;
import com.andersmmg.create_alerted.block.AlarmTypeManager;
import com.andersmmg.create_alerted.block.AlarmVisualType;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AlarmPeripheral implements IPeripheral {
    private final AlarmBlockEntity alarm;

    public AlarmPeripheral(AlarmBlockEntity alarm) {
        this.alarm = alarm;
    }

    @Override
    public String getType() {
        return "alarm";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof AlarmPeripheral o && alarm == o.alarm;
    }

    private AlarmBlockEntity requireAlive() throws LuaException {
        if (!alarm.isAlive() || alarm.getLevel() == null) {
            throw new LuaException("Alarm is no longer valid");
        }
        return alarm;
    }

    @LuaFunction(mainThread = true)
    public final boolean setAlarm(boolean on) throws LuaException {
        requireAlive().setAlarmOverride(on);
        return true;
    }

    @LuaFunction(mainThread = true)
    public final boolean isAlarmOn() throws LuaException {
        return requireAlive().getBlockState().getValue(AlarmBlock.POWERED);
    }

    @LuaFunction(mainThread = true)
    public final boolean isOverridden() throws LuaException {
        return requireAlive().getAlarmOverride() != null;
    }

    @LuaFunction(mainThread = true)
    public final boolean release() throws LuaException {
        requireAlive().setAlarmOverride(null);
        return true;
    }

    @LuaFunction(mainThread = true)
    public final int getColor() throws LuaException {
        return requireAlive().getColor();
    }

    @LuaFunction(mainThread = true)
    public final boolean setColor(Object color) throws LuaException {
        AlarmBlockEntity be = requireAlive();
        int rgb;
        if (color instanceof Number number) {
            double value = number.doubleValue();
            if (!Double.isFinite(value) || value != Math.floor(value) || value < 0 || value > 0xFFFFFF) {
                throw new LuaException("Color number must be a whole number between 0 and 0xFFFFFF");
            }
            rgb = (int) value;
        } else if (color instanceof String name) {
            DyeColor dye = DyeColor.byName(name.trim().toLowerCase(), null);
            if (dye == null) {
                throw new LuaException("Unknown color '" + name + "'. Valid names: " + colorNames());
            }
            rgb = dye.getTextureDiffuseColor() & 0xFFFFFF;
        } else {
            throw new LuaException("Expected a color number or dye name");
        }
        be.setColor(rgb);
        return true;
    }

    @LuaFunction(mainThread = true)
    public final List<Map<String, Object>> listColors() {
        List<Map<String, Object>> colors = new ArrayList<>();
        for (DyeColor dye : DyeColor.values()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", dye.getName());
            entry.put("color", dye.getTextureDiffuseColor() & 0xFFFFFF);
            colors.add(entry);
        }
        return colors;
    }

    private static String colorNames() {
        return String.join(", ", Arrays.stream(DyeColor.values()).map(DyeColor::getName).toList());
    }

    @LuaFunction(value = "getType", mainThread = true)
    public final String getSoundType() throws LuaException {
        return requireAlive().getTypeId().toString();
    }

    @LuaFunction(mainThread = true)
    public final boolean setType(String id) throws LuaException {
        AlarmBlockEntity be = requireAlive();
        ResourceLocation rl = parseId(id);
        if (AlarmTypeManager.INSTANCE.getType(rl) == null) {
            List<String> valid = AlarmTypeManager.INSTANCE.getOrder().stream().map(ResourceLocation::toString).toList();
            throw new LuaException("Unknown sound type '" + id + "'. Valid ids: " + String.join(", ", valid));
        }
        be.setTypeId(rl);
        return true;
    }

    @LuaFunction(mainThread = true)
    public final List<Map<String, Object>> listTypes() {
        List<Map<String, Object>> types = new ArrayList<>();
        for (ResourceLocation id : AlarmTypeManager.INSTANCE.getOrder()) {
            AlarmType type = AlarmTypeManager.INSTANCE.getType(id);
            if (type == null) continue;
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", id.toString());
            if (type.soundId() != null) entry.put("sound", type.soundId().toString());
            if (type.interval() != null) entry.put("interval", type.interval());
            types.add(entry);
        }
        return types;
    }

    @LuaFunction(mainThread = true)
    public final String getVisual() throws LuaException {
        return requireAlive().getVisualId().getPath();
    }

    @LuaFunction(mainThread = true)
    public final boolean setVisual(String id) throws LuaException {
        AlarmBlockEntity be = requireAlive();
        ResourceLocation rl = parseId(id);
        AlarmVisualType match = null;
        for (AlarmVisualType type : AlarmVisualType.values()) {
            if (type.id().equals(rl)) {
                match = type;
                break;
            }
        }
        if (match == null) {
            String valid = String.join(", ", Arrays.stream(AlarmVisualType.values()).map(t -> t.id().getPath()).toList());
            throw new LuaException("Unknown animation type '" + id + "'. Valid ids: " + valid);
        }
        be.setVisualId(match.id());
        return true;
    }

    @LuaFunction(mainThread = true)
    public final List<String> listVisuals() {
        return Arrays.stream(AlarmVisualType.values()).map(t -> t.id().getPath()).toList();
    }

    private static ResourceLocation parseId(String id) throws LuaException {
        if (id == null || id.isBlank()) {
            throw new LuaException("Expected an id string");
        }
        String full = id.contains(":") ? id : CreateAlerted.MODID + ":" + id;
        ResourceLocation rl = ResourceLocation.tryParse(full);
        if (rl == null) {
            throw new LuaException("Invalid id '" + id + "'");
        }
        return rl;
    }
}
