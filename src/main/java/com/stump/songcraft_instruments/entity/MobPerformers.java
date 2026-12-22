package com.stump.songcraft_instruments.entity;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldNoteSoundPacketUtil;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.networking.packet.instrument.util.NoteSoundPacketUtil;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * <p>Has mobs holding an instrument play it, now and then. Server side.</p>
 * When a mob picks up an instrument, it settles on one of the instrument's sound types, which it keeps until it lets
 * go of the instrument (it's kept in the mob's data, so it survives reloads). Every 5 to 10 seconds, it then plays
 * {@link #MIN_NOTES} to {@link #MAX_NOTES} notes picked at random from the instrument's range: as a block chord,
 * a rolled chord or a quick run of notes. It's meant as sparse, ambient playing, not as music.
 * <p>The range is the one players play the instrument in, on its note grid: sounds whose samples reach further,
 * for MIDI, don't go past it. Sounds that only play one note at a time, like the bass guitar's, play runs.</p>
 * <p>Note particles are colored from the mob's spawn egg, from its base color on low notes to its spots on high notes.
 * Mob notes are not player notes, so loopers don't record them and speakers don't relay them.</p>
 * <p>Allays near a playing looper take over one of its tracks instead (see {@link AllayBand}), and don't play
 * on their own while they do.</p>
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
public abstract class MobPerformers {

    /** How long a mob waits between playing, at least and at most, in ticks: 5 to 10 seconds */
    private static final int MIN_WAIT_TICKS = 100, MAX_WAIT_TICKS = 200;
    /** The fewest and most notes a mob plays at a time */
    public static final int MIN_NOTES = 3, MAX_NOTES = 5;
    /** The ticks between the notes of a rolled chord, and of a quick run */
    private static final int ROLL_TICKS = 2, RUN_TICKS = 4;
    /** How long the held notes of a chord (wind instruments, bowed strings, voices) are held, in ticks */
    private static final int MIN_HOLD_TICKS = 15, MAX_HOLD_TICKS = 30;
    /** How loud mobs play, half as loud as players do by default */
    private static final int VOLUME = NoteSoundMetadata.MAX_VOLUME / 2;
    /**
     * How many notes a row of an instrument's note grid has, and the whole grid: the range players play it in.
     * As the client's {@code GridInstrumentScreen} lays it out by default.
     */
    private static final int ROW_NOTES = 7, GRID_NOTES = ROW_NOTES * 3;

    /** How a mob plays its notes */
    private enum Style {
        /** All at once */
        BLOCK_CHORD(0),
        /** One after another, quickly, letting them ring together */
        ROLLED_CHORD(ROLL_TICKS),
        /** One after another, each letting go of the one before */
        RUN(RUN_TICKS);

        /** The ticks between the notes */
        private final int spacing;

        Style(final int spacing) {
            this.spacing = spacing;
        }
    }

    /** The key of the performance in the mob's persistent data */
    private static final String PERFORMANCE_TAG = SCInstrumentMod.MODID + ":performance";
    private static final String ITEM_TAG = "item", SOUND_TAG = "sound", NEXT_TAG = "next";
    /**
     * How long after an allay is handed an instrument it may still take the sound type the player plays it with,
     * as their client tells it, in ticks
     */
    private static final int HANDED_TICKS = 20;
    /**
     * The key of a handover in an allay's persistent data: the sound type a player told the server they play
     * an instrument with as they handed it over, waiting for the allay to hold it. Its keys follow.
     */
    private static final String HANDOVER_TAG = SCInstrumentMod.MODID + ":handover";
    private static final String PLAYER_TAG = "player", AT_TAG = "at";

    private static final Logger LOGGER = LogUtils.getLogger();


    //#region Instruments

    /**
     * A sound type of an instrument: either tapped notes or held notes
     * @param singleNote Whether it plays one note at a time, as the bass guitar does
     */
    record SoundSet(@Nullable NoteSound[] notes, @Nullable HeldNoteSound[] held, boolean singleNote) {
        int length() {
            return (notes != null) ? notes.length : held.length;
        }

        /** @return The sound type's ID, as recordings name it */
        ResourceLocation location() {
            return (notes != null) ? notes[0].baseSoundLocation : held[0].baseSoundLocation();
        }

        /** @return The sound of the given note that starts playing it: the attack of a held note */
        NoteSound attack(final int index) {
            return (notes != null) ? notes[index] : held[index].attack();
        }

        /** @return The lowest note of the range players play it in */
        int from() {
            final int lowerRows = (notes != null) ? notes[0].lowerRows : held[0].attack().lowerRows;
            return Math.min(lowerRows * ROW_NOTES, length() - 1);
        }

        /** @return Past the highest note of the range players play it in: samples past it are only reached by MIDI */
        int to() {
            final int lowerRows = (notes != null) ? notes[0].lowerRows : held[0].attack().lowerRows;
            return (lowerRows == 0) ? length() : Math.min(length(), from() + GRID_NOTES);
        }
    }
    private static SoundSet notes(final NoteSound[] notes) {
        return new SoundSet(notes, null, false);
    }
    private static SoundSet held(final HeldNoteSound[] held) {
        return new SoundSet(null, held, false);
    }
    /** A sound type that plays one note at a time, as its sound option on the client is marked */
    private static SoundSet singleNotes(final NoteSound[] notes) {
        return new SoundSet(notes, null, true);
    }

    /**
     * The sound types an instrument item offers, as its sound type options do on the client
     */
    record MobInstrument(ResourceLocation id, List<SoundSet> soundSets) {}

    private static @Nullable Map<Item, MobInstrument> instruments;

    private static Map<Item, MobInstrument> instruments() {
        if (instruments != null)
            return instruments;

        final Map<Item, MobInstrument> map = new HashMap<>();
        put(map, ModItems.WINDSONG_LYRE, notes(SCSounds.WINDSONG_LYRE_NOTE_SOUNDS));
        put(map, ModItems.VINTAGE_LYRE, notes(SCSounds.VINTAGE_LYRE_NOTE_SOUNDS));
        put(map, ModItems.FLORAL_ZITHER, notes(SCSounds.ZITHER_NEW_NOTE_SOUNDS), notes(SCSounds.ZITHER_OLD_NOTE_SOUNDS));
        put(map, ModItems.GLORIOUS_DRUM, notes(SCSounds.GLORIOUS_DRUM));
        put(map, ModItems.NIGHTWIND_HORN, held(SCSounds.NIGHTWIND_HORN));
        put(map, ModItems.UKULELE, notes(SCSounds.UKULELE));
        put(map, ModItems.DJEM_DJEM_DRUM, notes(SCSounds.DJEM_DJEM_DRUM));
        put(map, ModItems.VIOLIN,
            notes(SCSounds.VIOLIN_PIZZICATO), held(SCSounds.HEARTOPIA_VIOLIN), held(SCSounds.SKY_VIOLIN),
            held(SCSounds.FF14_VIOLIN), notes(SCSounds.FF14_FIDDLE), held(SCSounds.FF14_VIOLA), held(SCSounds.WWM_5));
        put(map, ModItems.GUITAR,
            notes(SCSounds.GUITAR), notes(SCSounds.GUITAR_STEEL), notes(SCSounds.SKY_GUITAR), notes(SCSounds.SKY_TOY_UKULELE),
            notes(SCSounds.HEARTOPIA_LUTE), notes(SCSounds.FF14_LUTE), notes(SCSounds.GW2_LUTE));
        put(map, ModItems.PIPA,
            notes(SCSounds.PIPA_REGULAR), notes(SCSounds.PIPA_TERMOLO), notes(SCSounds.SKY_PIPA), notes(SCSounds.WWM_3));
        put(map, ModItems.SHAMISEN, notes(SCSounds.SHAMISEN));
        // The hidden easter egg voices are left out, so mobs don't give them away
        put(map, ModItems.MICROPHONE,
            held(SCSounds.IRINA_BROCHIN), held(SCSounds.BASS_CHOIR), held(SCSounds.NOT_MIKU), held(SCSounds.NOT_TETO),
            held(SCSounds.NOT_TETO_SNEAKY), held(SCSounds.SKY_AURORA));
        put(map, ModItems.ELECTRIC_GUITAR,
            notes(SCSounds.GUITAR_CLEAN), held(SCSounds.FF14_CLEAN_GUITAR), held(SCSounds.SKY_LIGHT_GUITAR),
            notes(SCSounds.FF14_MUTED_GUITAR), held(SCSounds.GUITAR_DISTORTION), held(SCSounds.FF14_OVERDRIVEN_GUITAR),
            held(SCSounds.FF14_POWER_CHORDS_GUITAR), notes(SCSounds.GUITAR_HARMONICS), notes(SCSounds.FF14_SPECIAL_GUITAR));
        put(map, ModItems.BASS_GUITAR,
            singleNotes(SCSounds.BASS_PICKED), singleNotes(SCSounds.BASS_FINGER), singleNotes(SCSounds.BASS_SLAP));
        put(map, ModItems.TROMBONE,
            held(SCSounds.TROMBONE_PHGM), held(SCSounds.FF14_TROMBONE), held(SCSounds.TRUMPET_WESTGATE_STUDIOS),
            held(SCSounds.SKY_TRUMPET), held(SCSounds.FF14_TRUMPET), held(SCSounds.FF14_TUBA), held(SCSounds.GW2_HORN));
        put(map, ModItems.SAXOPHONE,
            held(SCSounds.HEARTOPIA_SAX), held(SCSounds.SKY_SAXOPHONE), held(SCSounds.FF14_SAXOPHONE),
            held(SCSounds.SAXOPHONE_TENOR), held(SCSounds.SAXOPHONE_BARITONE));
        put(map, ModItems.HARP,
            notes(SCSounds.HEARTOPIA_HARP), notes(SCSounds.FF14_HARP), notes(SCSounds.GW2_HARP), notes(SCSounds.WWM_1),
            notes(SCSounds.HEARTOPIA_LYRE), notes(SCSounds.GW2_MINSTREL));
        put(map, ModItems.CELLO, held(SCSounds.HEARTOPIA_CELLO), held(SCSounds.SKY_CELLO), held(SCSounds.FF14_CELLO));
        put(map, ModItems.DOUBLE_BASS,
            singleNotes(SCSounds.BASS_ACOUSTIC), notes(SCSounds.HEARTOPIA_ACOUSTIC_BASS), notes(SCSounds.SKY_CONTRABASS),
            held(SCSounds.FF14_DOUBLE_BASS));
        put(map, ModItems.STEEL_DRUM,
            notes(SCSounds.HEARTOPIA_HANG), notes(SCSounds.SKY_HANDPAN), notes(SCSounds.SKY_TRIUMPH_HANDPAN),
            notes(SCSounds.WWM_7), notes(SCSounds.FF14_TIMPANI));
        put(map, ModItems.CONCERTINA,
            held(SCSounds.HEARTOPIA_CONCERTINA), held(SCSounds.SKY_HARMONICA), held(SCSounds.HEARTOPIA_BAGPIPES));
        put(map, ModItems.FLUTE,
            held(SCSounds.SKY_FLUTE), held(SCSounds.SKY_TRANSVERSE_FLUTE), held(SCSounds.FF14_FLUTE), held(SCSounds.GW2_FLUTE),
            held(SCSounds.FF14_FIFE), held(SCSounds.HEARTOPIA_SOPRANO_RECORDER), held(SCSounds.FF14_OBOE),
            held(SCSounds.FF14_CLARINET));
        put(map, ModItems.XIAO,
            held(SCSounds.HEARTOPIA_XIAO), held(SCSounds.WWM_4), held(SCSounds.SKY_PANFLUTE), held(SCSounds.FF14_PANPIPES),
            held(SCSounds.SKY_HORN), held(SCSounds.FF14_HORN));
        put(map, ModItems.DRUM,
            notes(SCSounds.HEARTOPIA_CAJON), notes(SCSounds.HEARTOPIA_CONGA_BONGOS), notes(SCSounds.FF14_BONGO),
            notes(SCSounds.SKY_DRUM), notes(SCSounds.SKY_DUNDUN), notes(SCSounds.SKY_FORTUNE_DRUM),
            notes(SCSounds.FF14_MARCHING_DRUMS), notes(SCSounds.FF14_DRUM_KIT), notes(SCSounds.GW2_FRAME_DRUM),
            notes(SCSounds.SKY_TR_909), notes(SCSounds.SKY_DANCE), notes(SCSounds.SKY_CYMBALS));
        put(map, ModItems.KALIMBA,
            notes(SCSounds.HEARTOPIA_KALIMBA), notes(SCSounds.SKY_KALIMBA), notes(SCSounds.SKY_XYLOPHONE));
        put(map, ModItems.OCARINA,
            held(SCSounds.HEARTOPIA_OCARINA), held(SCSounds.SKY_OCARINA), held(SCSounds.SKY_MANTA_OCARINA),
            held(SCSounds.HEARTOPIA_CONCH_SHELLS));
        put(map, ModItems.ANIMAL_CALL,
            notes(SCSounds.SKY_BIRD_CALL), notes(SCSounds.SKY_CRAB_CALL), notes(SCSounds.SKY_FISH_CALL),
            notes(SCSounds.SKY_JELLY_CALL), notes(SCSounds.SKY_MANTA_CALL), notes(SCSounds.SKY_SPIRIT_MANTA_CALL),
            notes(SCSounds.SKY_MOTH_CALL), notes(SCSounds.SKY_KRILL_HORN));
        put(map, ModItems.SYNTH,
            notes(SCSounds.SKY_BASS_SYNTH), notes(SCSounds.SKY_CHIME_SYNTH), held(SCSounds.SYNTH_SINE),
            held(SCSounds.SYNTH_SQUARE), held(SCSounds.SYNTH_SAW), held(SCSounds.SYNTH_TRIANGLE));
        put(map, ModItems.BELL_CHIMES,
            notes(SCSounds.SKY_BELLS), notes(SCSounds.SKY_SMALL_BELL), notes(SCSounds.WWM_2), notes(SCSounds.GW2_BELL),
            notes(SCSounds.GW2_PELL));
        put(map, ModItems.NOTE_BLOCK_INSTRUMENT, Arrays.stream(NoteBlockInstrument.values())
            .filter(NoteBlockInstrument::isTunable)
            .map((instrument) -> notes(SCSounds.getNoteBlockSounds(instrument)))
            .toArray(SoundSet[]::new));
        put(map, ModItems.GW2_BASS, notes(SCSounds.GW2_BASS));
        // Instruments played as blocks
        put(map, ModItems.KEYBOARD,
            notes(SCSounds.KEYBOARD_YAMAHA_C5), notes(SCSounds.HEARTOPIA), notes(SCSounds.SKY_PIANO),
            notes(SCSounds.SKY_GRAND_PIANO), notes(SCSounds.SKY_WINTER_PIANO), notes(SCSounds.FF14_PIANO),
            notes(SCSounds.KEYBOARD_GW2), notes(SCSounds.KEYBOARD_ELECTRIC), notes(SCSounds.KEYBOARD_HARPSICHORD),
            held(SCSounds.GW2_ORGAN), held(SCSounds.GW2_QUAGGAN_ORGAN));
        put(map, ModItems.DRUMSET,
            notes(SCSounds.DRUMSET_STANDARD), notes(SCSounds.DRUMSET_POWER), notes(SCSounds.DRUMSET_ORCHESTRAL),
            notes(SCSounds.DRUMSET_COZY), notes(SCSounds.DRUMSET_GW2));
        put(map, ModItems.KOTO, notes(SCSounds.KOTO), notes(SCSounds.WWM_6));
        put(map, ModItems.MICROPHONE_STAND,
            held(SCSounds.IRINA_BROCHIN), held(SCSounds.BASS_CHOIR), held(SCSounds.NOT_MIKU), held(SCSounds.NOT_TETO),
            held(SCSounds.NOT_TETO_SNEAKY), held(SCSounds.SKY_AURORA));
        put(map, ModItems.GW2_VERDARACH, held(SCSounds.GW2_VERDARACH));

        return instruments = map;
    }
    private static void put(final Map<Item, MobInstrument> map, final RegistryObject<Item> item, final SoundSet... soundSets) {
        map.put(item.get(), new MobInstrument(item.getId(), List.of(soundSets)));
    }

    static @Nullable Item heldInstrument(final Mob mob) {
        final Item main = mob.getMainHandItem().getItem();
        if (instruments().containsKey(main))
            return main;
        final Item off = mob.getOffhandItem().getItem();
        return instruments().containsKey(off) ? off : null;
    }

    /** @return Whether the mob holds an instrument it plays */
    public static boolean holdsInstrument(final Mob mob) {
        return heldInstrument(mob) != null;
    }

    /** @return The sound types of the instrument the mob holds, or null if it holds none */
    static @Nullable MobInstrument instrumentOf(final Mob mob) {
        final Item item = heldInstrument(mob);
        return (item == null) ? null : instruments().get(item);
    }

    //#endregion


    //#region Performance

    /** @return The index of the sound type the mob plays its instrument with, or -1 if it holds none */
    static int soundIndex(final Mob mob) {
        final CompoundTag performance = performance(mob);
        return (performance == null) ? -1 : performance.getInt(SOUND_TAG);
    }

    /**
     * Has an allay just handed an instrument by a player play it with the sound type they play it with,
     * rather than one at random. Only the player it took the instrument from can, right as it takes it.
     * <p>The player's word may come before or after the server has the allay take the instrument, and before or after
     * the allay notices it took it, so it's kept until the allay holds the instrument, for {@link #HANDED_TICKS}.</p>
     * @param itemId The instrument the player handed over
     * @param soundType The sound type they play it with, as their client set it
     */
    public static void takeSoundType(final Allay allay, final Player from, final ResourceLocation itemId,
                                     final ResourceLocation soundType) {
        final CompoundTag handover = new CompoundTag();
        handover.putUUID(PLAYER_TAG, from.getUUID());
        handover.putString(ITEM_TAG, itemId.toString());
        handover.putString(SOUND_TAG, soundType.toString());
        handover.putLong(AT_TAG, allay.level().getGameTime());
        allay.getPersistentData().put(HANDOVER_TAG, handover);
        applyHandover(allay);
    }

    /**
     * Has the allay take the sound type of the instrument it was handed, once it holds it.
     * A handover not taken within {@link #HANDED_TICKS} is dropped.
     */
    private static void applyHandover(final Mob mob) {
        final CompoundTag data = mob.getPersistentData();
        if (!data.contains(HANDOVER_TAG, Tag.TAG_COMPOUND) || !(mob instanceof Allay allay))
            return;
        final CompoundTag handover = data.getCompound(HANDOVER_TAG);
        final long now = mob.level().getGameTime(), at = handover.getLong(AT_TAG);
        final Item item = heldInstrument(mob);

        // Not holding it yet: the server may not have had it take the instrument
        if ((item == null) || !handover.getString(ITEM_TAG).equals(ForgeRegistries.ITEMS.getKey(item).toString())) {
            if (now - at > HANDED_TICKS) {
                data.remove(HANDOVER_TAG);
                LOGGER.debug("Allay {} never took the {} it was handed; it holds {}",
                    mob.getUUID(), handover.getString(ITEM_TAG), (item == null) ? "no instrument" : ForgeRegistries.ITEMS.getKey(item));
            }
            return;
        }
        data.remove(HANDOVER_TAG);

        final boolean fromPlayer = allay.getBrain().getMemory(MemoryModuleType.LIKED_PLAYER)
            .map(handover.getUUID(PLAYER_TAG)::equals).orElse(false);
        if (!fromPlayer) {
            LOGGER.debug("Allay {} didn't take the sound type of the {} it was handed: it likes another player",
                mob.getUUID(), handover.getString(ITEM_TAG));
            return;
        }
        // A fresh performance: one kept from an earlier time the allay held the same instrument must not stand in
        // for it. The player's client only tells of a handover to an allay with empty hands
        data.remove(PERFORMANCE_TAG);
        final CompoundTag performance = performance(mob);

        final String soundType = handover.getString(SOUND_TAG);
        final List<SoundSet> soundSets = instruments().get(item).soundSets();
        for (int i = 0; i < soundSets.size(); i++) {
            if (soundSets.get(i).location().toString().equals(soundType)) {
                performance.putInt(SOUND_TAG, i);
                return;
            }
        }
        LOGGER.debug("Allay {} can't play the {} with {}, which allays don't use", mob.getUUID(), handover.getString(ITEM_TAG), soundType);
    }

    /**
     * Where an allay sits in a looper's band: the track it plays and its place in the line-up, kept with its
     * performance, so it survives reloads and is forgotten once the allay lets go of its instrument
     * @param recording The {@link com.stump.songcraft_instruments.recording.Recording#hashCode hash} of the record
     * the track is of
     * @param order Its join order, which places it in the line-up
     * @param looperPos The looper block whose band it's in, or null if it's not in one of a looper block
     * @param vehicle The looper minecart or boat whose band it's in, or null if it's not in one of a vehicle.
     * Without either, the allay was let go of, and only takes its seat back once it joins a band by itself
     */
    record Seat(int recording, int track, long order, @Nullable BlockPos looperPos, @Nullable UUID vehicle) {
        /** @return Whether the allay is still in the band, and goes back to it as it's loaded again */
        boolean hasHome() {
            return (looperPos != null) || (vehicle != null);
        }
    }
    private static final String SEAT_TAG = "seat", RECORDING_TAG = "recording", TRACK_TAG = "track", ORDER_TAG = "order",
        LOOPER_POS_TAG = "looper_pos", VEHICLE_TAG = "vehicle";

    /** @return Where the mob last sat in a band while holding its instrument, or null if it hasn't */
    static @Nullable Seat seat(final Mob mob) {
        final CompoundTag performance = performance(mob);
        if ((performance == null) || !performance.contains(SEAT_TAG, Tag.TAG_COMPOUND))
            return null;
        final CompoundTag seat = performance.getCompound(SEAT_TAG);
        return new Seat(seat.getInt(RECORDING_TAG), seat.getInt(TRACK_TAG), seat.getLong(ORDER_TAG),
            seat.contains(LOOPER_POS_TAG, Tag.TAG_COMPOUND)
                ? NbtUtils.readBlockPos(seat.getCompound(LOOPER_POS_TAG)) : null,
            seat.hasUUID(VEHICLE_TAG) ? seat.getUUID(VEHICLE_TAG) : null);
    }
    static void setSeat(final Mob mob, final Seat seat) {
        final CompoundTag performance = performance(mob);
        if (performance == null)
            return;
        final CompoundTag tag = new CompoundTag();
        tag.putInt(RECORDING_TAG, seat.recording());
        tag.putInt(TRACK_TAG, seat.track());
        tag.putLong(ORDER_TAG, seat.order());
        if (seat.looperPos() != null)
            tag.put(LOOPER_POS_TAG, NbtUtils.writeBlockPos(seat.looperPos()));
        if (seat.vehicle() != null)
            tag.putUUID(VEHICLE_TAG, seat.vehicle());
        performance.put(SEAT_TAG, tag);
    }
    /**
     * Has the mob forget the band it's in, as it's let go of, keeping its track and place in the line-up
     * for when it joins a looper playing the same record by itself
     */
    static void leaveHome(final Mob mob) {
        final Seat seat = seat(mob);
        if ((seat != null) && seat.hasHome())
            setSeat(mob, new Seat(seat.recording(), seat.track(), seat.order(), null, null));
    }

    /** Has the mob play its instrument with another of its sound types, until it lets go of it */
    static void setSoundIndex(final Mob mob, final int index) {
        final CompoundTag performance = performance(mob);
        if (performance != null)
            performance.putInt(SOUND_TAG, index);
    }

    /**
     * @return The mob's performance on the instrument it holds, settling on a new one if it just picked it up,
     * or null if it holds none
     */
    private static @Nullable CompoundTag performance(final Mob mob) {
        final CompoundTag data = mob.getPersistentData();
        final Item item = heldInstrument(mob);
        if (item == null) {
            data.remove(PERFORMANCE_TAG);
            return null;
        }

        final String itemId = ForgeRegistries.ITEMS.getKey(item).toString();
        final MobInstrument instrument = instruments().get(item);
        if (data.contains(PERFORMANCE_TAG, Tag.TAG_COMPOUND)) {
            final CompoundTag performance = data.getCompound(PERFORMANCE_TAG);
            if (performance.getString(ITEM_TAG).equals(itemId)
                    && (performance.getInt(SOUND_TAG) < instrument.soundSets().size())
                    && performance.contains(NEXT_TAG, Tag.TAG_LONG))
                return performance;
        }

        final RandomSource random = mob.getRandom();
        final CompoundTag performance = new CompoundTag();
        performance.putString(ITEM_TAG, itemId);
        performance.putInt(SOUND_TAG, random.nextInt(instrument.soundSets().size()));
        performance.putLong(NEXT_TAG, mob.level().getGameTime() + waitTicks(random));
        data.put(PERFORMANCE_TAG, performance);
        return performance;
    }

    private static int waitTicks(final RandomSource random) {
        return Mth.nextInt(random, MIN_WAIT_TICKS, MAX_WAIT_TICKS);
    }

    /**
     * @return The given number of different notes picked at random from the given range, or all of them if it has fewer
     * @param from The lowest note
     * @param to Past the highest note
     */
    static int[] randomNotes(final RandomSource random, final int from, final int to, final int count) {
        final List<Integer> range = new ArrayList<>();
        for (int note = from; note < to; note++)
            range.add(note);
        final int[] notes = new int[Math.min(count, range.size())];
        for (int i = 0; i < notes.length; i++)
            notes[i] = range.remove(random.nextInt(range.size()));
        return notes;
    }

    //#endregion


    //#region Playing

    @SubscribeEvent
    public static void onEquipmentChange(final LivingEquipmentChangeEvent event) {
        // Settles on a new performance as soon as the mob picks up an instrument, and forgets it once it lets go,
        // so picking the same instrument back up starts afresh.
        // A performance the mob already has for the instrument it holds is kept: it never let go of it since.
        // Mobs aren't told what they held before a reload, so on their first tick after one, they seem to have just
        // picked their instrument up, and would otherwise get a new sound type every time the world loads
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide
                || (event.getSlot().getType() != EquipmentSlot.Type.HAND))
            return;
        performance(mob);
        applyHandover(mob);
    }

    @SubscribeEvent
    public static void onLivingTick(final LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || !mob.isAlive())
            return;
        if (heldInstrument(mob) == null) {
            // An allay that let go of its instrument forgets how it played it, even if the change went unnoticed,
            // so a performance kept from then can't be mistaken for that of an instrument it's handed later.
            // Only allays, as reading a mob's persistent data gives every mob some to save
            if (mob instanceof Allay)
                mob.getPersistentData().remove(PERFORMANCE_TAG);
            return;
        }

        applyHandover(mob);
        final CompoundTag performance = performance(mob);
        final long now = mob.level().getGameTime();
        // Playing along with a looper; once done, it waits a while before playing on its own again
        if (AllayBand.isPlayingAlong(mob)) {
            performance.putLong(NEXT_TAG, now + waitTicks(mob.getRandom()));
            return;
        }
        if (now < performance.getLong(NEXT_TAG))
            return;
        performance.putLong(NEXT_TAG, now + waitTicks(mob.getRandom()));
        perform(mob, performance);
    }

    private static void perform(final Mob mob, final CompoundTag performance) {
        final MobInstrument instrument = instruments().get(heldInstrument(mob));
        final SoundSet sounds = instrument.soundSets().get(performance.getInt(SOUND_TAG));
        final RandomSource random = mob.getRandom();

        final int from = sounds.from(), to = sounds.to();
        final int[] notes = randomNotes(random, from, to, Mth.nextInt(random, MIN_NOTES, MAX_NOTES));
        final Style style = sounds.singleNote() ? Style.RUN : Style.values()[random.nextInt(Style.values().length)];
        // The held notes of a chord are let go of together, once the last one was held a while
        final int chordRelease = (notes.length - 1) * style.spacing + Mth.nextInt(random, MIN_HOLD_TICKS, MAX_HOLD_TICKS);
        final int[] colors = colors(mob);

        for (int i = 0; i < notes.length; i++) {
            final int note = notes[i];
            final int delay = i * style.spacing;
            final int color = gradient((note - from) / (float) Math.max(1, to - from - 1), colors);

            if (sounds.notes() != null) {
                final NoteSound sound = sounds.notes()[note];
                schedule(mob, delay, false, () -> NoteSoundPacketUtil.sendPlayerPlayNotePackets(mob, sound, meta(mob, instrument, color)));
            } else {
                final HeldNoteSound sound = sounds.held()[note];
                schedule(mob, delay, false, () -> HeldNoteSoundPacketUtil.sendPlayerPlayNotePackets(
                    mob, sound, meta(mob, instrument, color), HeldSoundPhase.ATTACK));
                // A run lets go of each note as the next one starts, the last one as long after
                final int releaseDelay = (style == Style.RUN) ? delay + style.spacing : chordRelease;
                schedule(mob, releaseDelay, true, () -> HeldNoteSoundPacketUtil.sendPlayerPlayNotePackets(
                    mob, sound, meta(mob, instrument, color), HeldSoundPhase.RELEASE));
            }
        }
    }

    /**
     * @return The metadata of a note played where the mob is now (it may have moved since it began playing)
     */
    private static NoteSoundMetadata meta(final Mob mob, final MobInstrument instrument, final int color) {
        return new NoteSoundMetadata(mob.blockPosition(), 0, VOLUME, color, instrument.id(), Optional.empty());
    }

    //#endregion


    //#region Colors

    /** Colors for mobs without a spawn egg: a rainbow */
    private static final int[] RAINBOW = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5555FF, 0xFF55FF};

    /**
     * @return The colors of the mob's spawn egg, from its base color to its spots
     */
    private static int[] colors(final Mob mob) {
        final SpawnEggItem egg = ForgeSpawnEggItem.fromEntityType(mob.getType());
        return (egg == null) ? RAINBOW : new int[] {egg.getColor(0), egg.getColor(1)};
    }

    /**
     * @return The color at {@code t} (0 to 1) along a gradient through the given colors
     */
    private static int gradient(final float t, final int[] colors) {
        final float scaled = Mth.clamp(t, 0, 1) * (colors.length - 1);
        final int index = Math.min((int) scaled, colors.length - 2);
        final float local = scaled - index;

        final int from = colors[index], to = colors[index + 1];
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            final int a = (from >> shift) & 0xFF, b = (to >> shift) & 0xFF;
            result |= Math.round(a + (b - a) * local) << shift;
        }
        return result;
    }

    //#endregion


    //#region Scheduling

    /** @param release Whether the action releases a held note, which is sent even if the mob is gone */
    private record Scheduled(int tick, Mob mob, boolean release, Runnable action) {}
    private static final List<Scheduled> SCHEDULED = new ArrayList<>();

    private static void schedule(final Mob mob, final int delay, final boolean release, final Runnable action) {
        if (delay <= 0) {
            action.run();
            return;
        }
        SCHEDULED.add(new Scheduled(mob.getServer().getTickCount() + delay, mob, release, action));
    }

    @SubscribeEvent
    public static void onServerTick(final TickEvent.ServerTickEvent event) {
        if ((event.phase != TickEvent.Phase.END) || SCHEDULED.isEmpty())
            return;

        final int now = event.getServer().getTickCount();
        final List<Runnable> due = new ArrayList<>();
        for (final Iterator<Scheduled> it = SCHEDULED.iterator(); it.hasNext(); ) {
            final Scheduled scheduled = it.next();
            if (scheduled.tick() > now)
                continue;
            it.remove();
            // Notes of a mob that is gone are dropped, but releases still go out so no note is left hanging
            if (scheduled.release() || scheduled.mob().isAlive())
                due.add(scheduled.action());
        }
        due.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) {
        SCHEDULED.clear();
        AllayBand.clearClaims();
    }

    //#endregion
}
