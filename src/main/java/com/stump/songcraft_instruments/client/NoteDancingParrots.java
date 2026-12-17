package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.ModBlocks;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * <p>Has parrots dance to a playing looper the way they dance to a jukebox, and for a while to any note played near
 * them: by players and mobs on their instruments, and through speakers and loopers.
 * Notes played by an entity come from the entity, and relayed notes from the block or vehicle relaying them.</p>
 * Every tick, vanilla stops a parrot dancing unless a jukebox is next to it. So once the parrots have moved for the
 * tick, those dancing to music are set dancing again, as a jukebox does, and so are drawn dancing.
 * A parrot that a jukebox has dancing already is left to it.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public class NoteDancingParrots {

    /** How close a parrot must be to the music to dance to it, as close as to a jukebox */
    public static final double DANCE_RANGE = 3.46;
    /**
     * How long a parrot keeps dancing after the last note it heard, in ticks,
     * so it dances through pauses and the notes mobs play every 5 to 10 seconds
     */
    private static final int NOTE_DANCE_TICKS = 200;

    /** What a parrot dances to: a playing looper, or the notes it heard last, until the given game time */
    private static final class Dance {
        private @Nullable BlockPos looper;
        private @Nullable Vec3 noteSource;
        private long noteDanceUntil;
    }

    /** The parrots dancing to music */
    private static final Map<Parrot, Dance> DANCERS = new WeakHashMap<>();


    @SubscribeEvent
    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        danceTo(event);
    }

    @SubscribeEvent
    public static void onHeldNoteSoundPlayed(final HeldNoteSoundPlayedEvent event) {
        if (event.phase == HeldSoundPhase.ATTACK)
            danceTo(event);
    }

    private static void danceTo(final InstrumentPlayedEvent<?> event) {
        final Level level = event.level();
        if (!level.isClientSide || event.soundMeta().volume() <= 0)
            return;

        final Vec3 source = event.entityInfo()
            .map((info) -> info.entity.position())
            .orElseGet(() -> event.soundMeta().pos().getCenter());

        for (final Parrot parrot : level.getEntitiesOfClass(Parrot.class, new AABB(source, source).inflate(DANCE_RANGE))) {
            final Dance dance = DANCERS.computeIfAbsent(parrot, (p) -> new Dance());
            dance.noteSource = source;
            dance.noteDanceUntil = level.getGameTime() + NOTE_DANCE_TICKS;
        }
    }

    /**
     * Has the parrots around a looper that started playing dance to it until it stops, or stops those dancing to it
     */
    public static void onLooperPlayState(final Level level, final BlockPos looper, final boolean playing) {
        if (playing) {
            for (final Parrot parrot : level.getEntitiesOfClass(Parrot.class, new AABB(looper).inflate(3)))
                DANCERS.computeIfAbsent(parrot, (p) -> new Dance()).looper = looper;
            return;
        }
        for (final Dance dance : DANCERS.values())
            if (looper.equals(dance.looper))
                dance.looper = null;
    }

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent event) {
        if ((event.phase != TickEvent.Phase.END) || DANCERS.isEmpty())
            return;
        final Level level = Minecraft.getInstance().level;
        if (level == null) {
            DANCERS.clear();
            return;
        }

        final long now = level.getGameTime();
        for (final Iterator<Map.Entry<Parrot, Dance>> it = DANCERS.entrySet().iterator(); it.hasNext(); ) {
            final Map.Entry<Parrot, Dance> entry = it.next();
            final Parrot parrot = entry.getKey();
            final Dance dance = entry.getValue();
            if (parrot.isRemoved() || (parrot.level() != level)) {
                it.remove();
                continue;
            }

            // A looper that's gone or that the parrot flew away from has it stop, as a jukebox would
            if ((dance.looper != null) && (!dance.looper.closerToCenterThan(parrot.position(), DANCE_RANGE)
                    || !level.getBlockState(dance.looper).is(ModBlocks.LOOPER.get())))
                dance.looper = null;
            if ((dance.noteSource != null) && (now >= dance.noteDanceUntil))
                dance.noteSource = null;
            if ((dance.looper == null) && (dance.noteSource == null)) {
                it.remove();
                continue;
            }

            // Dancing to a jukebox already
            if (parrot.isPartyParrot())
                continue;
            if (dance.looper != null)
                parrot.setRecordPlayingNearby(dance.looper, true);
            else if (dance.noteSource.closerThan(parrot.position(), DANCE_RANGE))
                parrot.setRecordPlayingNearby(BlockPos.containing(dance.noteSource), true);
        }
    }
}
