package com.stump.songcraft_instruments.forge;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.config.ModServerConfigs;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;

/**
 * The mod's entry point on Forge
 */
@Mod(SCInstrumentMod.MODID)
public class SCInstrumentModForge {

    public SCInstrumentModForge() {
        SCInstrumentMod.init();
        ModLoadingContext.get().registerConfig(Type.SERVER, ModServerConfigs.CONFIGS);

        CommonUtil.runOnClient(() -> () -> {
            ClientHooks.registerListeners();
            ModLoadingContext.get().registerConfig(Type.CLIENT, ModClientConfigs.CONFIGS, ModClientConfigs.FILE_NAME);
        });
    }
}
