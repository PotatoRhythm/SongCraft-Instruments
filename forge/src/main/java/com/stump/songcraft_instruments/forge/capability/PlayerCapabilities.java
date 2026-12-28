package com.stump.songcraft_instruments.forge.capability;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * The data the mod keeps of players, saved along with them
 */
public final class PlayerCapabilities {
    public static final Capability<InstrumentOpen> INSTRUMENT_OPEN = CapabilityManager.get(new CapabilityToken<>() {});
    public static final Capability<RecordingCapability> RECORDING = CapabilityManager.get(new CapabilityToken<>() {});

    private PlayerCapabilities() {}


    @EventBusSubscriber(bus = Bus.MOD, modid = SCInstrumentMod.MODID)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegisterCapabilities(final RegisterCapabilitiesEvent event) {
            event.register(InstrumentOpen.class);
            event.register(RecordingCapability.class);
        }
    }

    @EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
    public static final class Attachment {
        @SubscribeEvent
        public static void onAttachCapabilities(final AttachCapabilitiesEvent<Entity> event) {
            if (!(event.getObject() instanceof Player player))
                return;

            // The names are part of the players' saved data
            if (!player.getCapability(INSTRUMENT_OPEN).isPresent())
                event.addCapability(new ResourceLocation(SCInstrumentMod.MODID, "instrument_caps"), new SavedCapabilityProvider<>(
                    INSTRUMENT_OPEN, InstrumentOpen::new, InstrumentOpen::saveNBTData, InstrumentOpen::loadNBTData
                ));
            if (!player.getCapability(RECORDING).isPresent())
                event.addCapability(new ResourceLocation(SCInstrumentMod.MODID, "emi_caps"), new SavedCapabilityProvider<>(
                    RECORDING, RecordingCapability::new, RecordingCapability::saveNBTData, RecordingCapability::loadNBTData
                ));
        }
    }
}
