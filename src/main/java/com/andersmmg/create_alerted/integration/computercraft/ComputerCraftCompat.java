package com.andersmmg.create_alerted.integration.computercraft;

import com.andersmmg.create_alerted.CreateAlerted;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ComputerCraftCompat {
    private ComputerCraftCompat() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RegisterCapabilitiesEvent.class, event ->
                event.registerBlockEntity(PeripheralCapability.get(), CreateAlerted.ALARM_BLOCK_ENTITY.get(),
                        (be, side) -> new AlarmPeripheral(be)));
    }
}
