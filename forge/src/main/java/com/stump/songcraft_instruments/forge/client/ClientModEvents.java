package com.stump.songcraft_instruments.forge.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.ClientInitiator;
import com.stump.songcraft_instruments.client.ClientSetup;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentThemeLoader;
import com.stump.songcraft_instruments.client.gui.options.GridInstrumentOptionsScreen;
import com.stump.songcraft_instruments.client.keymap.InstrumentKeyMappings;
import com.stump.songcraft_instruments.client.mob.FoxCarriedInstruments;
import com.stump.songcraft_instruments.client.particle.CustomNoteParticleProvider;
import com.stump.songcraft_instruments.client.render.LooperRenderer;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.particle.ModParticles;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.model.SeparateTransformsModel;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Registers what the client needs of the mod
 */
@EventBusSubscriber(bus = Bus.MOD, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public final class ClientModEvents {

    private ClientModEvents() {}

    @SubscribeEvent
    public static void onClientSetup(final FMLClientSetupEvent event) {
        ClientInitiator.initClient();
        ClientSetup.registerBlockEntityRenderers();
        event.enqueueWork(ClientSetup::registerMenuScreens);

        // The mod's settings, opened from the mod list
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenFactory.class,
            () -> new ConfigScreenFactory((minecraft, screen) -> new GridInstrumentOptionsScreen(screen))
        );
    }

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        ClientSetup.registerEntityRenderers(event::registerEntityRenderer);
    }
    @SubscribeEvent
    public static void onRegisterParticleProviders(final RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.CUSTOM_NOTE.get(), CustomNoteParticleProvider::new);
    }
    @SubscribeEvent
    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        InstrumentKeyMappings.MAPPINGS.forEach(event::register);
    }
    @SubscribeEvent
    public static void onRegisterReloadListeners(final RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) InstrumentThemeLoader::reload);
    }

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(final ModelEvent.RegisterGeometryLoaders event) {
        event.register("separate_transforms", SeparateTransformsModel.Loader.INSTANCE);
    }
    @SubscribeEvent
    public static void onRegisterAdditionalModels(final ModelEvent.RegisterAdditional event) {
        LooperRenderer.MODELS.forEach(event::register);
    }
    @SubscribeEvent
    public static void onModifyBakingResult(final ModelEvent.ModifyBakingResult event) {
        FoxCarriedInstruments.wrapModels(event.getModels());
    }

    @SubscribeEvent
    public static void onBuildCreativeTab(final BuildCreativeModeTabContentsEvent event) {
        event.acceptAll(ModItems.getCreativeStacks(event.getTabKey()));
    }
}
