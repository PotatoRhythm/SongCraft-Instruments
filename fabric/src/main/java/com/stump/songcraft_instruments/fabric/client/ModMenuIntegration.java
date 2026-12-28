package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.client.gui.options.GridInstrumentOptionsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Opens the mod's settings from Mod Menu
 */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return GridInstrumentOptionsScreen::new;
    }
}
