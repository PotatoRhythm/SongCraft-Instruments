package com.stump.songcraft_instruments;

import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class SCCreativeModeTabs {

    private static final Registrar<CreativeModeTab> TABS = Registrar.create(Registries.CREATIVE_MODE_TAB);

    public static void register() {
        TABS.register();
    }

    public static final RegistryEntry<CreativeModeTab> INSTRUMENTS_TAB =
            TABS.register("instruments_tab", () -> Services.PLATFORM.createTabBuilder(null)
                    .title(Component.translatable("songcraft_instruments.itemGroup.instruments"))
                    .icon(() -> new ItemStack(ModItems.ELECTRIC_GUITAR.get()))
                    .build()
            );

    public static final RegistryEntry<CreativeModeTab> MUSIC_PRODUCTION_TAB =
            TABS.register("music_production_tab", () -> Services.PLATFORM.createTabBuilder(INSTRUMENTS_TAB.getKey())
                    .title(Component.translatable("itemGroup.songcraft_instruments.music_production_tab"))
                    .icon(() -> new ItemStack(ModItems.LOOPER.get()))
                    .build()
            );
}
