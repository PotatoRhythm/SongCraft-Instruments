package com.stump.songcraft_instruments.server;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.recording.Recording;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Caps how many notes a player may play at once and over a second, so that nobody can flood the players around
 * them (or a record, and everyone around its looper) with notes. Notes past the cap are dropped: not played to
 * anyone else, and not recorded. Imported records are held to the same caps, per part.
 * <p>
 * New notes count towards these caps. Stops (dampens and releases) have their own, twice as large caps:
 * each note played can be stopped, so a player keeping to the note caps never reaches them. Only a modified client
 * sending stops on their own does, which would otherwise flood every player in the dimension (releases are sent to all
 * of them) and a record being recorded.
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
public final class NoteRateLimit {
    /** The most notes played in a single tick; enough for a 10 finger chord or a full strum */
    public static final int MAX_NOTES_PER_TICK = 16;
    /** The most notes played over any {@link #WINDOW_TICKS} ticks */
    public static final int MAX_NOTES_PER_SECOND = 60;
    private static final int WINDOW_TICKS = 20;

    /** The most stops (dampens and releases) in a single tick, and over any {@link #WINDOW_TICKS} ticks */
    public static final int MAX_STOPS_PER_TICK = MAX_NOTES_PER_TICK * 2, MAX_STOPS_PER_SECOND = MAX_NOTES_PER_SECOND * 2;

    private static final Map<UUID, Window> PLAYER_WINDOWS = new HashMap<>(), PLAYER_STOP_WINDOWS = new HashMap<>();

    /**
     * The ticks of the notes counted over the last {@link #WINDOW_TICKS} ticks
     */
    private static final class Window {
        private final ArrayDeque<Integer> noteTicks = new ArrayDeque<>();
        private final int maxPerTick, maxPerSecond;

        Window() {
            this(MAX_NOTES_PER_TICK, MAX_NOTES_PER_SECOND);
        }
        Window(final int maxPerTick, final int maxPerSecond) {
            this.maxPerTick = maxPerTick;
            this.maxPerSecond = maxPerSecond;
        }

        /**
         * Counts a note at the given tick, unless it would go over a cap. Ticks must not go backwards.
         * @return Whether the note is within the caps
         */
        boolean tryCount(final int tick) {
            while (!noteTicks.isEmpty() && noteTicks.peekFirst() <= tick - WINDOW_TICKS)
                noteTicks.removeFirst();

            if (noteTicks.size() >= maxPerSecond)
                return false;

            int notesThisTick = 0;
            for (var it = noteTicks.descendingIterator(); it.hasNext() && it.next() == tick; )
                notesThisTick++;
            if (notesThisTick >= maxPerTick)
                return false;

            noteTicks.addLast(tick);
            return true;
        }
    }

    private NoteRateLimit() {}

    /**
     * Counts a new note played by the player. Server only.
     * @return Whether the note may be played; false if the player is playing too many notes
     */
    public static boolean tryPlay(final ServerPlayer player) {
        return PLAYER_WINDOWS.computeIfAbsent(player.getUUID(), (id) -> new Window())
            .tryCount(player.server.getTickCount());
    }

    /**
     * Counts a stop (a dampen or a release) sent by the player. Server only.
     * @return Whether the stop may go through; false if the player is sending too many
     */
    public static boolean tryStop(final ServerPlayer player) {
        return PLAYER_STOP_WINDOWS.computeIfAbsent(player.getUUID(), (id) -> new Window(MAX_STOPS_PER_TICK, MAX_STOPS_PER_SECOND))
            .tryCount(player.server.getTickCount());
    }

    /**
     * @return Whether any part of the recording plays more notes than a player could play live
     */
    public static boolean isExceededBy(final Recording recording) {
        final Window[] windows = new Window[recording.performers().size()];

        // Notes are sorted by timestamp, so each part's ticks go forwards
        for (int i = 0; i < recording.noteCount(); i++) {
            final int[] note = recording.note(i);
            if (!isNewNote(note))
                continue;

            final int performer = note[Recording.PERFORMER];
            if (windows[performer] == null)
                windows[performer] = new Window();
            if (!windows[performer].tryCount(note[Recording.TIMESTAMP]))
                return true;
        }

        return false;
    }

    private static boolean isNewNote(final int[] note) {
        return switch (note[Recording.TYPE]) {
            case Recording.TYPE_REGULAR -> true;
            case Recording.TYPE_HELD -> note[Recording.HELD_PHASE] == Recording.PHASE_ATTACK;
            default -> false;
        };
    }

    @SubscribeEvent
    public static void onPlayerLeave(final PlayerLoggedOutEvent event) {
        PLAYER_WINDOWS.remove(event.getEntity().getUUID());
        PLAYER_STOP_WINDOWS.remove(event.getEntity().getUUID());
    }
}
