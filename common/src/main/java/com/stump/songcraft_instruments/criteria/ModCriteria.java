package com.stump.songcraft_instruments.criteria;

import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.advancements.CriteriaTriggers.register;

//NOTE: There to make it load on setup too
public class ModCriteria {
    public static void load() {}

    public static final InstrumentPlayedTrigger INSTRUMENT_PLAYED_TRIGGER = register(new InstrumentPlayedTrigger());

    public static void onInstrumentPlayed(final InstrumentPlayedEvent<?> event) {
        if (event.level().isClientSide)
            return;

        // Only get player events
        if (!event.isByPlayer())
            return;

        final Item instrument = BuiltInRegistries.ITEM.get(event.soundMeta().instrumentId());
        // Perhaps troll packets
        if (instrument == null)
            return;

        INSTRUMENT_PLAYED_TRIGGER.trigger(
            (ServerPlayer) event.entityInfo().get().entity,
            new ItemStack(instrument),
            soundIdOf(event.sound())
        );
    }

    /**
     * @return The ID of the sound a note was played with, e.g. songcraft_instruments:microphone_dog
     */
    private static @Nullable ResourceLocation soundIdOf(final Object sound) {
        if (sound instanceof NoteSound noteSound)
            return noteSound.baseSoundLocation;
        if (sound instanceof HeldNoteSound heldNoteSound)
            return heldNoteSound.baseSoundLocation();
        return null;
    }


    public static final RecordInjectedTrigger RECORD_INJECTED_TRIGGER = register(new RecordInjectedTrigger());
}