package com.github.zahisuku.powergrid_illuminations.neoforge;

import dev.architectury.registry.registries.RegistrySupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.patryk3211.powergrid.circuits.components.ComponentRegistry;
import org.patryk3211.powergrid.circuits.components.Component;
import org.patryk3211.powergrid.circuits.schematic.ComponentFootprint;

import com.github.zahisuku.powergrid_illuminations.circuits.components.LedComponent;
import org.patryk3211.powergrid.PowerGrid;

import static com.github.zahisuku.powergrid_illuminations.PowerGridIlluminations.MOD_ID;

public final class ModComponents {
    public static final DeferredRegister<Component> COMPONENTS =
            DeferredRegister.create(ComponentRegistry.REGISTRY_KEY, MOD_ID);

    public static final DeferredHolder<Component, LedComponent> LED_COMPONENT =
            COMPONENTS.register("led_component", () -> new LedComponent(
                    new ComponentFootprint.Builder(3, 3, null, "component." + PowerGrid.MOD_ID)
                            .addPadSharedText(0, 1, 0, "generic.cathode", "generic.cathode.short")
                            .addPadSharedText(2, 1, 1, "generic.anode", "generic.anode.short")
                            .withItem()
                            .withOutline()
                            .build()
            ));

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }

    private ModComponents() {}
}