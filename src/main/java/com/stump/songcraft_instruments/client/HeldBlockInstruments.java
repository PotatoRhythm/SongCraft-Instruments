package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.block.blockentity.drumset.DrumsetMotion;
import com.stump.songcraft_instruments.block.blockentity.keyboard.KeyboardKeys;
import com.stump.songcraft_instruments.block.blockentity.koto.KotoStrings;
import com.stump.songcraft_instruments.block.blockentity.microphone.MicrophonePulse;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * <p>The moving parts of block instruments mobs hold and play (see {@link BlockInstrumentHolding}): the keyboard's
 * keys, the koto's strings, the drumset's drums and cymbals and the microphone stand's mic. Placed instruments keep
 * theirs in their block entity; a held one has none, so its mob keeps them here.</p>
 * The note listeners move them along with the notes the mob plays, as they do a placed instrument's, and the item's
 * model shows them as the mob's held instrument is drawn.
 */
@OnlyIn(Dist.CLIENT)
public final class HeldBlockInstruments {

    /** A mob's moving parts, of the instruments it played while holding them */
    private static final class Parts {
        private @Nullable KeyboardKeys keys;
        private @Nullable KotoStrings strings;
        private @Nullable DrumsetMotion drums;
        private @Nullable MicrophonePulse pulse;
    }

    private static final Map<Entity, Parts> PARTS = new WeakHashMap<>();

    private HeldBlockInstruments() {}


    /**
     * @return The keys of the keyboard the mob that played the event's note holds, if a mob holding one played it
     */
    public static Optional<KeyboardKeys> keysPlayedOn(final InstrumentPlayedEvent<?> event) {
        return partsOf(event, ModItems.KEYBOARD.get()).map((parts) ->
            (parts.keys != null) ? parts.keys : (parts.keys = new KeyboardKeys()));
    }

    /** As {@link #keysPlayedOn}, for the koto's strings */
    public static Optional<KotoStrings> stringsPlayedOn(final InstrumentPlayedEvent<?> event) {
        return partsOf(event, ModItems.KOTO.get()).map((parts) ->
            (parts.strings != null) ? parts.strings : (parts.strings = new KotoStrings()));
    }

    /** As {@link #keysPlayedOn}, for the drumset's drums and cymbals */
    public static Optional<DrumsetMotion> drumsPlayedOn(final InstrumentPlayedEvent<?> event) {
        return partsOf(event, ModItems.DRUMSET.get()).map((parts) ->
            (parts.drums != null) ? parts.drums : (parts.drums = new DrumsetMotion()));
    }

    /** As {@link #keysPlayedOn}, for the microphone stand's mic */
    public static Optional<MicrophonePulse> pulsePlayedOn(final InstrumentPlayedEvent<?> event) {
        return partsOf(event, ModItems.MICROPHONE_STAND.get()).map((parts) ->
            (parts.pulse != null) ? parts.pulse : (parts.pulse = new MicrophonePulse()));
    }

    /**
     * @return The moving parts of the mob that played the event's note, if a mob holding the given instrument did
     */
    private static Optional<Parts> partsOf(final InstrumentPlayedEvent<?> event, final Item instrument) {
        if (!event.level().isClientSide || !event.isByEntity() || !(event.entityInfo().get().entity instanceof Mob mob)
            || !(mob.getMainHandItem().is(instrument) || mob.getOffhandItem().is(instrument)))
            return Optional.empty();

        return Optional.of(PARTS.computeIfAbsent(mob, (entity) -> new Parts()));
    }


    /**
     * @return The keys of the given keyboard, if a mob holds it and played it; null to show it at rest
     */
    public static @Nullable KeyboardKeys keysOf(final @Nullable ItemStack stack) {
        final Parts parts = partsHolding(stack);
        return (parts == null) ? null : parts.keys;
    }

    /** As {@link #keysOf}, for the koto's strings */
    public static @Nullable KotoStrings stringsOf(final @Nullable ItemStack stack) {
        final Parts parts = partsHolding(stack);
        return (parts == null) ? null : parts.strings;
    }

    /** As {@link #keysOf}, for the drumset's drums and cymbals */
    public static @Nullable DrumsetMotion drumsOf(final @Nullable ItemStack stack) {
        final Parts parts = partsHolding(stack);
        return (parts == null) ? null : parts.drums;
    }

    /** As {@link #keysOf}, for the microphone stand's mic */
    public static @Nullable MicrophonePulse pulseOf(final @Nullable ItemStack stack) {
        final Parts parts = partsHolding(stack);
        return (parts == null) ? null : parts.pulse;
    }

    /**
     * @return The moving parts of the mob holding the given stack, this very one, if one that played does
     */
    private static @Nullable Parts partsHolding(final @Nullable ItemStack stack) {
        if ((stack == null) || stack.isEmpty())
            return null;

        for (final Map.Entry<Entity, Parts> entry : PARTS.entrySet())
            if ((entry.getKey() instanceof Mob mob) && ((mob.getMainHandItem() == stack) || (mob.getOffhandItem() == stack)))
                return entry.getValue();
        return null;
    }
}
