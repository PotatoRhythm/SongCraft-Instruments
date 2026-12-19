package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enumType.SoundType;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SAllaySoundTypePacket;
import com.stump.songcraft_instruments.sound.SoundOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Tells the server the sound type the player plays an instrument with as they hand it to an allay,
 * so the allay plays it the same way (see {@code MobPerformers#takeSoundType}). Instruments an allay picks up
 * any other way still get a sound type at random.
 */
@EventBusSubscriber(modid = SCInstrumentMod.MODID, bus = Bus.FORGE, value = Dist.CLIENT)
public abstract class AllayHandover {

    /** The setting each instrument's sound type is chosen with, as its screen's sound type option uses */
    private static @Nullable Map<Item, EnumValue<? extends SoundType>> soundTypes;

    private static Map<Item, EnumValue<? extends SoundType>> soundTypes() {
        if (soundTypes != null)
            return soundTypes;

        final Map<Item, EnumValue<? extends SoundType>> map = new HashMap<>();
        put(map, ModItems.FLORAL_ZITHER, ModClientConfigs.ZITHER_SOUND_TYPE);
        put(map, ModItems.PIPA, ModClientConfigs.PIPA_SOUND_TYPE);
        put(map, ModItems.KEYBOARD, ModClientConfigs.KEYBOARD_SOUND_TYPE);
        put(map, ModItems.DRUMSET, ModClientConfigs.DRUMSET_SOUND_TYPE);
        put(map, ModItems.GUITAR, ModClientConfigs.GUITAR_SOUND_TYPE);
        put(map, ModItems.BASS_GUITAR, ModClientConfigs.BASS_GUITAR_SOUND_TYPE);
        put(map, ModItems.ELECTRIC_GUITAR, ModClientConfigs.ELECTRIC_GUITAR_SOUND_TYPE);
        put(map, ModItems.VIOLIN, ModClientConfigs.VIOLIN_SOUND_TYPE);
        put(map, ModItems.MICROPHONE, ModClientConfigs.MICROPHONE_SOUND_TYPE);
        put(map, ModItems.MICROPHONE_STAND, ModClientConfigs.MICROPHONE_SOUND_TYPE);
        put(map, ModItems.SAXOPHONE, ModClientConfigs.SAXOPHONE_SOUND_TYPE);
        put(map, ModItems.TROMBONE, ModClientConfigs.TROMBONE_SOUND_TYPE);
        put(map, ModItems.KOTO, ModClientConfigs.KOTO_SOUND_TYPE);
        put(map, ModItems.HARP, ModClientConfigs.HARP_SOUND_TYPE);
        put(map, ModItems.CELLO, ModClientConfigs.CELLO_SOUND_TYPE);
        put(map, ModItems.DOUBLE_BASS, ModClientConfigs.DOUBLE_BASS_SOUND_TYPE);
        put(map, ModItems.STEEL_DRUM, ModClientConfigs.STEEL_DRUM_SOUND_TYPE);
        put(map, ModItems.CONCERTINA, ModClientConfigs.CONCERTINA_SOUND_TYPE);
        put(map, ModItems.FLUTE, ModClientConfigs.FLUTE_SOUND_TYPE);
        put(map, ModItems.XIAO, ModClientConfigs.XIAO_SOUND_TYPE);
        put(map, ModItems.DRUM, ModClientConfigs.DRUM_SOUND_TYPE);
        put(map, ModItems.KALIMBA, ModClientConfigs.KALIMBA_SOUND_TYPE);
        put(map, ModItems.OCARINA, ModClientConfigs.OCARINA_SOUND_TYPE);
        put(map, ModItems.ANIMAL_CALL, ModClientConfigs.ANIMAL_CALL_SOUND_TYPE);
        put(map, ModItems.SYNTH, ModClientConfigs.SYNTH_SOUND_TYPE);
        put(map, ModItems.BELL_CHIMES, ModClientConfigs.BELL_CHIMES_SOUND_TYPE);
        put(map, ModItems.NOTE_BLOCK_INSTRUMENT, ModClientConfigs.NOTE_BLOCK_SOUND_TYPE);
        return soundTypes = map;
    }
    private static void put(final Map<Item, EnumValue<? extends SoundType>> map, final RegistryObject<Item> item,
                            final EnumValue<? extends SoundType> soundType) {
        map.put(item.get(), soundType);
    }

    @SubscribeEvent
    public static void onEntityInteract(final PlayerInteractEvent.EntityInteract event) {
        // An allay only takes an item when its hands are empty
        if (!event.getLevel().isClientSide || !(event.getTarget() instanceof Allay allay) || !allay.getMainHandItem().isEmpty())
            return;

        final ItemStack stack = event.getItemStack();
        final EnumValue<? extends SoundType> setting = soundTypes().get(stack.getItem());
        if (setting == null)
            return;

        final SoundOption option = setting.get().getSoundArr().get();
        final ResourceLocation soundType = option.isHeld()
            ? option.getHeldSounds()[0].baseSoundLocation()
            : option.getNoteSounds()[0].baseSoundLocation;
        // Sent after the interaction itself, so the server has the allay take the instrument first
        SCPacketHandler.sendToServer(new C2SAllaySoundTypePacket(allay.getId(), ForgeRegistries.ITEMS.getKey(stack.getItem()), soundType));
    }
}
