package com.stump.songcraft_instruments.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStandGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.StrollThroughVillageGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * <p>Lets the mobs around a note hear it. Server side.</p>
 * Mobs that are not hostile turn to look at whoever plays, or at the speaker or looper playing,
 * and some react to the music in their own way (see {@link ListeningReaction}).
 * Allays dance like they do to a jukebox.
 * <p>Listening comes last: only mobs with nothing else to do stop for music (see {@link #hasOtherGoal} and {@link #isBusy}),
 * so pets keep following, villagers keep to their work and bed times, and other mods' AI goes first.</p>
 * Parrots dance on the client's end (see {@link com.stump.songcraft_instruments.client.mob.NoteDancingParrots}).
 */
public abstract class MusicListeners {

    /**
     * How long mobs keep listening, and reacting (see {@link ListeningReaction}), after the last note they heard, in ticks:
     * long enough for rests, short enough that they move on soon after the music
     */
    public static final int LISTEN_TICKS = 100;
    /** How long mobs listen before they get bored, and how long they then ignore music for, in ticks */
    public static final int MIN_ATTENTION_TICKS = 200, MAX_ATTENTION_TICKS = 800,
        MIN_BORED_TICKS = 600, MAX_BORED_TICKS = 1200;
    /** How close mobs must be to the music to turn and listen */
    public static final double LISTEN_RANGE = 8;
    /** How close allays must be to the music to dance, as close as to a jukebox */
    public static final double ALLAY_DANCE_RANGE = 10;
    /** How much further off mobs already listening or dancing stay with the music, so they don't start and stop at the edge */
    public static final double STAY_MARGIN = 3;
    /** How far notes are heard, the furthest of the above */
    private static final double HEAR_RANGE = Math.max(LISTEN_RANGE, ALLAY_DANCE_RANGE) + STAY_MARGIN;
    /**
     * How long a mob keeps listening, and reacting, while something else briefly comes up, in ticks.
     * What must come first ends it at once, as does a goal that has the mob go somewhere
     */
    public static final int INTERRUPTION_TICKS = 40;

    /**
     * What mobs run AI goals for when they have nothing else to do. A mob running only these is idle;
     * any other goal, other mods' included, is something it's busy with
     */
    private static final Set<Class<? extends Goal>> IDLE_GOALS = Set.of(RandomStrollGoal.class,
        StrollThroughVillageGoal.class, RandomStandGoal.class, RandomLookAroundGoal.class, LookAtPlayerGoal.class,
        FloatGoal.class, SitWhenOrderedToGoal.class);

    /** The sources that were already heard this tick, so chords look for listeners only once */
    private static final Set<Object> HEARD_THIS_TICK = new HashSet<>();
    private static long heardTick = -1;
    private static @Nullable ResourceKey<Level> heardLevel;

    /**
     * Lets the mobs around a played note hear it
     * @param performer The entity who played it, or null when it was relayed by a speaker or looper
     * @param source Where the note came from
     */
    public static void hearNote(final Level level, final @Nullable Entity performer, final Vec3 source) {
        if (level.isClientSide)
            return;

        if ((level.getGameTime() != heardTick) || (level.dimension() != heardLevel)) {
            HEARD_THIS_TICK.clear();
            heardTick = level.getGameTime();
            heardLevel = level.dimension();
        }
        // Entity IDs for performers, block positions for relays
        if (!HEARD_THIS_TICK.add((performer != null) ? (Object) performer.getId() : BlockPos.containing(source)))
            return;

        for (final Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(source, source).inflate(HEAR_RANGE)))
            if ((mob != performer) && (mob instanceof IMusicListener listener))
                listener.songcraft_instruments$hearNote(performer, source);
    }

    /**
     * @return Whether the given mob runs any goal but wandering, looking around, staying afloat or sitting as it was told,
     * which goes before music: a pet following its owner, a tempted or breeding animal, and any other mod's goal
     */
    public static boolean hasOtherGoal(final Mob mob) {
        return mob.goalSelector.getRunningGoals().anyMatch((goal) -> !isIdleGoal(goal.getGoal()));
    }

    /** @return Whether a goal has the given mob wander about, so no other goal has it go anywhere */
    public static boolean isWandering(final Mob mob) {
        return mob.goalSelector.getRunningGoals().anyMatch((goal) -> (goal.getGoal() instanceof RandomStrollGoal)
            || (goal.getGoal() instanceof StrollThroughVillageGoal));
    }

    /**
     * @return Whether the given mob's brain, if it has one (villagers...), has it do anything but idle, which goes before
     * music: working, meeting, resting, panicking or anything else. An allay is also busy while it has a player
     * it brings items to, as it follows them about.
     */
    public static boolean isBusy(final Mob mob) {
        if (mob.getBrain().getActiveNonCoreActivity().filter((activity) -> !isIdleActivity(mob, activity)).isPresent())
            return true;
        return (mob instanceof Allay) && mob.getBrain().hasMemoryValue(MemoryModuleType.LIKED_PLAYER);
    }

    /** Piglins celebrate while they dance to music, so that doesn't keep them from listening */
    private static boolean isIdleActivity(final Mob mob, final Activity activity) {
        return (activity == Activity.IDLE) || ((activity == Activity.CELEBRATE) && (mob instanceof Piglin));
    }

    /**
     * @return Whether the given mob is too hostile to listen to music: all monsters but piglins that aren't angry at anyone
     */
    public static boolean isHostile(final Mob mob) {
        if (mob instanceof Piglin piglin)
            return piglin.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT);
        return mob instanceof Enemy;
    }

    private static boolean isIdleGoal(final Goal goal) {
        for (final Class<? extends Goal> idle : IDLE_GOALS)
            if (idle.isInstance(goal))
                return true;
        return false;
    }
}
