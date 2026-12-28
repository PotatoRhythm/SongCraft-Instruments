package com.stump.songcraft_instruments.menu;

import com.stump.songcraft_instruments.entity.vehicle.LooperVehicleMenu;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public class ModMenus {
    public static final Registrar<MenuType<?>> MENUS = Registrar.create(Registries.MENU);
    public static void register() {
        MENUS.register();
    }

    public static final RegistryEntry<MenuType<LooperVehicleMenu>> LOOPER_VEHICLE = MENUS.register("looper_vehicle", () ->
        new MenuType<>(LooperVehicleMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );
}
