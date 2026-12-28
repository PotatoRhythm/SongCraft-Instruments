package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.client.ClientInitiator;
import com.stump.songcraft_instruments.client.ClientSetup;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentThemeLoader;
import com.stump.songcraft_instruments.client.keymap.InstrumentKeyMappings;
import com.stump.songcraft_instruments.client.particle.CustomNoteParticleProvider;
import com.stump.songcraft_instruments.fabric.ProtocolCheck;
import com.stump.songcraft_instruments.fabric.client.model.ModModels;
import com.stump.songcraft_instruments.particle.ModParticles;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.config.ModConfig;

import java.util.concurrent.CompletableFuture;

/**
 * The entry point of the mod's client on Fabric
 */
public class SCInstrumentModFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientHooks.registerListeners();
        ForgeConfigRegistry.INSTANCE.register(SCInstrumentMod.MODID, ModConfig.Type.CLIENT, ModClientConfigs.CONFIGS, ModClientConfigs.FILE_NAME);

        ClientInitiator.initClient();
        ClientSetup.registerBlockEntityRenderers();
        ClientSetup.registerMenuScreens();
        ClientSetup.registerEntityRenderers(new ClientSetup.EntityRendererRegistrar() {
            @Override
            public <T extends Entity> void register(final EntityType<? extends T> type, final EntityRendererProvider<T> provider) {
                EntityRendererRegistry.register(type, provider);
            }
        });
        ParticleFactoryRegistry.getInstance().register(ModParticles.CUSTOM_NOTE.get(), CustomNoteParticleProvider::new);
        InstrumentKeyMappings.MAPPINGS.forEach(KeyBindingHelper::registerKeyBinding);
        ModModels.register();

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return new ResourceLocation(SCInstrumentMod.MODID, "instrument_themes");
            }
            @Override
            public void onResourceManagerReload(final ResourceManager resources) {
                InstrumentThemeLoader.reload(resources);
            }
        });

        ClientLoginNetworking.registerGlobalReceiver(ProtocolCheck.CHANNEL, (client, handler, buf, listeners) ->
            CompletableFuture.completedFuture(ProtocolCheck.write())
        );
        ClientFabricEvents.register();
    }
}
