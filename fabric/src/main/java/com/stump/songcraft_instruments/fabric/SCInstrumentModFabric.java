package com.stump.songcraft_instruments.fabric;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.config.ModServerConfigs;
import com.stump.songcraft_instruments.fabric.platform.FabricRegistrar;
import com.stump.songcraft_instruments.item.ModItems;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.fml.config.ModConfig;

/**
 * The mod's entry point on Fabric
 */
public class SCInstrumentModFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        SCInstrumentMod.init();
        FabricRegistrar.registerAll();
        ForgeConfigRegistry.INSTANCE.register(SCInstrumentMod.MODID, ModConfig.Type.SERVER, ModServerConfigs.CONFIGS);

        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, entries) ->
            BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).ifPresent((key) ->
                ModItems.getCreativeStacks(key).forEach(entries::accept)
            )
        );

        ProtocolCheck.register();
        CommonFabricEvents.register();
    }
}
