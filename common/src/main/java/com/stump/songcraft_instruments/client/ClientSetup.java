package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.block.blockentity.ModBlockEntities;
import com.stump.songcraft_instruments.client.gui.LooperVehicleScreen;
import com.stump.songcraft_instruments.client.render.CarriedBlockBoatRenderer;
import com.stump.songcraft_instruments.client.render.DrumsetRenderer;
import com.stump.songcraft_instruments.client.render.KeyboardRenderer;
import com.stump.songcraft_instruments.client.render.KeyboardStandRenderer;
import com.stump.songcraft_instruments.client.render.KotoRenderer;
import com.stump.songcraft_instruments.client.render.LooperMinecartRenderer;
import com.stump.songcraft_instruments.client.render.LooperRenderer;
import com.stump.songcraft_instruments.client.render.MicrophoneStandRenderer;
import com.stump.songcraft_instruments.entity.ModEntities;
import com.stump.songcraft_instruments.menu.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class ClientSetup {

    public static void registerBlockEntityRenderers() {
        BlockEntityRenderers.register(ModBlockEntities.DRUMSET.get(), DrumsetRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.KEYBOARD.get(), KeyboardRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.KEYBOARD_STAND.get(), KeyboardStandRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.MICROPHONE_STAND.get(), MicrophoneStandRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.KOTO.get(), KotoRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.LOOPER.get(), LooperRenderer::new);
    }

    /** To be called on the main thread */
    public static void registerMenuScreens() {
        MenuScreens.register(ModMenus.LOOPER_VEHICLE.get(), LooperVehicleScreen::new);
    }

    public static void registerEntityRenderers(final EntityRendererRegistrar registrar) {
        registrar.register(ModEntities.LOOPER_BOAT.get(), CarriedBlockBoatRenderer::new);
        registrar.register(ModEntities.SPEAKER_BOAT.get(), CarriedBlockBoatRenderer::new);
        registrar.register(ModEntities.LOOPER_MINECART.get(), LooperMinecartRenderer::new);
        registrar.register(ModEntities.SPEAKER_MINECART.get(), (context) -> new MinecartRenderer<>(context, ModelLayers.MINECART));
    }

    @FunctionalInterface
    public interface EntityRendererRegistrar {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider);
    }
}