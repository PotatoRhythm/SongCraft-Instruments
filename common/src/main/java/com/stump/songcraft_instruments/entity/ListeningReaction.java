package com.stump.songcraft_instruments.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.ai.behavior.GateBehavior;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.BegGoal;
import net.minecraft.world.entity.ai.goal.OfferFlowerGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.animal.sniffer.SnifferAi;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a mob does while it listens to music, besides standing still and watching. Server side.
 * <p>Every reaction is something the mob already does in vanilla, shown through vanilla's own states,
 * so clients need nothing extra. A reaction ends with the listening but for what's left of its vanilla animation,
 * and only takes back what it started itself. What it leaves in a mob's saved memories runs out by itself.</p>
 * @see MusicListeners
 */
public abstract class ListeningReaction<M extends Mob> {

    /** The duration of reactions that last for as long as the mob listens */
    private static final int WHILE_LISTENING = Integer.MAX_VALUE;
    /** The longest a mob takes to first react, so that a group doesn't react all at once */
    private static final int MAX_FIRST_DELAY = 40;

    protected final M mob;
    private final int minTicks, maxTicks, minPause, maxPause;
    /** How long the mob must have listened before it reacts, in ticks */
    private final int warmUp;

    private boolean active;
    /** Since when the mob has been listening, or -1 while it isn't */
    private long listeningSince = -1;
    /** The game times the current reaction ends at, and the next may start at */
    private long endsAt, nextAt;

    private ListeningReaction(final M mob, final int minTicks, final int maxTicks, final int minPause, final int maxPause) {
        this(mob, minTicks, maxTicks, minPause, maxPause, 0);
    }

    /**
     * @param minTicks How long the reaction lasts at least, in ticks
     * @param minPause How long until the mob may react again at least, in ticks
     * @param warmUp How long the mob must have listened before it reacts, in ticks
     */
    private ListeningReaction(final M mob, final int minTicks, final int maxTicks, final int minPause, final int maxPause,
                              final int warmUp) {
        this.mob = mob;
        this.minTicks = minTicks;
        this.maxTicks = maxTicks;
        this.minPause = minPause;
        this.maxPause = maxPause;
        this.warmUp = warmUp;
        nextAt = mob.level().getGameTime() + mob.getRandom().nextInt(MAX_FIRST_DELAY);
    }

    /**
     * @return A new reaction for the given mob, or null if its kind has none
     */
    public static @Nullable ListeningReaction<?> of(final Mob mob) {
        if (mob instanceof Wolf wolf)
            return new WolfTilt(wolf);
        if (mob instanceof Fox fox)
            return new FoxTilt(fox);
        if (mob instanceof Piglin piglin)
            return new PiglinDance(piglin);
        if (mob instanceof Goat goat)
            return new GoatHeadbang(goat);
        if (mob instanceof IronGolem golem)
            return new GolemFlower(golem);
        if (mob instanceof Panda panda)
            return new PandaSit(panda);
        if (mob instanceof Frog frog)
            return new FrogCroak(frog);
        if (mob instanceof Sniffer sniffer)
            return new SnifferJoy(sniffer);
        if (mob instanceof Cat cat)
            return new CatSit(cat);
        // Camels are horses too
        if (mob instanceof Camel camel)
            return new CamelSit(camel);
        if (mob instanceof AbstractHorse horse)
            return new HorseRear(horse);
        return null;
    }

    /**
     * Starts, keeps up or ends the reaction. Called every tick, after the mob's goals and brain ran
     * and after a listening mob was told to look at the music, so reactions may change where it looks
     * @param listening Whether the mob is listening to music
     */
    public void tick(final boolean listening) {
        final long now = mob.level().getGameTime();
        if (!listening)
            listeningSince = -1;
        else if (listeningSince < 0)
            listeningSince = now;

        if (active) {
            if (listening && (now < endsAt) && canContinue()) {
                keepUp();
                return;
            }
            active = false;
            nextAt = now + Mth.nextInt(mob.getRandom(), minPause, maxPause);
            stop();
        } else if (listening && (now >= nextAt) && (now >= listeningSince + warmUp) && canStart()) {
            active = true;
            endsAt = now + Mth.nextInt(mob.getRandom(), minTicks, maxTicks);
            start();
        }
    }

    protected abstract boolean canStart();
    protected boolean canContinue() {
        return true;
    }

    protected abstract void start();
    /** Called every tick of the reaction after the first */
    protected void keepUp() {}
    protected abstract void stop();

    /**
     * @return Whether the mob runs an AI goal or brain behavior of the given type
     */
    protected boolean isRunning(final Class<?> type) {
        if (mob.goalSelector.getRunningGoals().anyMatch((goal) -> type.isInstance(goal.getGoal())))
            return true;
        for (final BehaviorControl<?> behavior : mob.getBrain().getRunningBehaviors())
            if (type.isInstance(behavior))
                return true;
        return false;
    }


    //#region Reactions

    /** Wolves tilt their heads now and then, as they do when begging */
    private static class WolfTilt extends ListeningReaction<Wolf> {
        WolfTilt(final Wolf wolf) {
            super(wolf, 20, 40, 200, 400);
        }

        @Override
        protected boolean canStart() {
            return !mob.isAngry() && !mob.isInterested();
        }
        @Override
        protected boolean canContinue() {
            return !mob.isAngry();
        }
        @Override
        protected void start() {
            mob.setIsInterested(true);
        }
        @Override
        protected void stop() {
            if (!isRunning(BegGoal.class))
                mob.setIsInterested(false);
        }
    }

    /** Foxes tilt their heads now and then, as they do when stalking prey */
    private static class FoxTilt extends ListeningReaction<Fox> {
        FoxTilt(final Fox fox) {
            super(fox, 20, 40, 200, 400);
        }

        @Override
        protected boolean canStart() {
            return !mob.isInterested() && !mob.isCrouching();
        }
        @Override
        protected void start() {
            mob.setIsInterested(true);
        }
        /** Foxes without prey straighten their heads at the start of every tick */
        @Override
        protected void keepUp() {
            mob.setIsInterested(true);
        }
        @Override
        protected void stop() {
            mob.setIsInterested(false);
        }
    }

    /**
     * Piglins dance as they do after a hunt, by remembering one: they set their dance from their memories every tick.
     * Anger, gold and fear come before celebrating to them, and the memories fade by themselves if not kept up.
     */
    private static class PiglinDance extends ListeningReaction<Piglin> {
        private static final long MEMORY_TICKS = 20;

        PiglinDance(final Piglin piglin) {
            super(piglin, WHILE_LISTENING, WHILE_LISTENING, 20, 20);
        }

        /** Not while celebrating an actual hunt */
        @Override
        protected boolean canStart() {
            return !mob.getBrain().hasMemoryValue(MemoryModuleType.CELEBRATE_LOCATION);
        }
        @Override
        protected void start() {
            keepUp();
        }
        @Override
        protected void keepUp() {
            final Brain<Piglin> brain = mob.getBrain();
            brain.setMemoryWithExpiry(MemoryModuleType.CELEBRATE_LOCATION, mob.blockPosition(), MEMORY_TICKS);
            brain.setMemoryWithExpiry(MemoryModuleType.DANCING, true, MEMORY_TICKS);
        }
        @Override
        protected void stop() {
            mob.getBrain().eraseMemory(MemoryModuleType.CELEBRATE_LOCATION);
            mob.getBrain().eraseMemory(MemoryModuleType.DANCING);
        }
    }

    /**
     * Goats headbang, nodding down hard and back up to the music.
     * Done by where they look, which clients smooth between ticks, rather than by the head lowering before a ram, which they don't
     */
    private static class GoatHeadbang extends ListeningReaction<Goat> {
        /** The ticks of a nod, the first half of them looking down */
        private static final int NOD_TICKS = 12;
        /** How fast the head moves up and down, in degrees a tick */
        private static final float NOD_SPEED = 12;
        /** Where the goat looks on the way down: this far ahead of it towards the music, and this far below its eyes */
        private static final double DOWN_AHEAD = 1, DOWN_BELOW = 1.5;

        GoatHeadbang(final Goat goat) {
            super(goat, WHILE_LISTENING, WHILE_LISTENING, 20, 20);
        }

        @Override
        protected boolean canStart() {
            return true;
        }
        @Override
        protected void start() {
            keepUp();
        }
        @Override
        protected void keepUp() {
            final LookControl look = mob.getLookControl();
            final double x = look.getWantedX(), y = look.getWantedY(), z = look.getWantedZ();
            if ((mob.tickCount % NOD_TICKS) >= (NOD_TICKS / 2)) {
                look.setLookAt(x, y, z, mob.getHeadRotSpeed(), NOD_SPEED);
                return;
            }
            final double dx = x - mob.getX(), dz = z - mob.getZ();
            final double distance = Math.max(Math.sqrt((dx * dx) + (dz * dz)), 0.01);
            look.setLookAt(mob.getX() + ((dx / distance) * DOWN_AHEAD), mob.getEyeY() - DOWN_BELOW,
                mob.getZ() + ((dz / distance) * DOWN_AHEAD), mob.getHeadRotSpeed(), NOD_SPEED);
        }
        /** Goats look where they like again by themselves */
        @Override
        protected void stop() {}
    }

    /** Iron golems offer a poppy, as they do to villagers, once the music has played to them for 10 seconds */
    private static class GolemFlower extends ListeningReaction<IronGolem> {
        private static final int WARM_UP_TICKS = 200;

        /**
         * Golems lower the poppy by themselves after 400 ticks, so it's offered again before then:
         * at 50 ticks left, as the arm sways every 70 ticks and so is at the same place as at 400
         */
        private static final int RENEW_AT = 50;

        GolemFlower(final IronGolem golem) {
            super(golem, WHILE_LISTENING, WHILE_LISTENING, 20, 20, WARM_UP_TICKS);
        }

        @Override
        protected boolean canStart() {
            return mob.getOfferFlowerTick() == 0;
        }
        @Override
        protected void start() {
            mob.offerFlower(true);
        }
        @Override
        protected void keepUp() {
            if (mob.getOfferFlowerTick() <= RENEW_AT)
                mob.offerFlower(true);
        }
        @Override
        protected void stop() {
            if (!isRunning(OfferFlowerGoal.class))
                mob.offerFlower(false);
        }
    }

    /**
     * Pandas sit down. Not worried ones, which stand back up every tick,
     * nor those holding an item, which they would start to eat
     */
    private static class PandaSit extends ListeningReaction<Panda> {
        PandaSit(final Panda panda) {
            super(panda, WHILE_LISTENING, WHILE_LISTENING, 20, 20);
        }

        @Override
        protected boolean canStart() {
            return mob.canPerformAction() && !mob.isWorried() && mob.getMainHandItem().isEmpty()
                && mob.onGround() && !mob.isInWater();
        }
        @Override
        protected boolean canContinue() {
            return !mob.isInWater();
        }
        @Override
        protected void start() {
            mob.sit(true);
        }
        @Override
        protected void stop() {
            mob.sit(false);
        }
    }

    /** Frogs croak now and then, for as long as they do by themselves */
    private static class FrogCroak extends ListeningReaction<Frog> {
        FrogCroak(final Frog frog) {
            super(frog, 60, 60, 60, 160);
        }

        @Override
        protected boolean canStart() {
            return (mob.getPose() == Pose.STANDING) && !mob.isInWaterOrBubble() && !mob.isInLava();
        }
        @Override
        protected void start() {
            mob.setPose(Pose.CROAKING);
            mob.playAmbientSound();
        }
        /** Leaves the pose alone if the frog has since jumped or caught something */
        @Override
        protected void stop() {
            if (mob.getPose() == Pose.CROAKING)
                mob.setPose(Pose.STANDING);
        }
    }

    /**
     * Sniffers feel happy now and then, as they do after digging up a seed: two rounds of the 2 second animation.
     * Not through their brain, which ends it at a random time, often partway through a round.
     * <p>Sniffing would take the animation over, so the reaction ends any sniffing going on, and keeps the sniffer from
     * starting again until done as being tempted with food does. That memory runs out by itself, even across a reload.</p>
     */
    private static class SnifferJoy extends ListeningReaction<Sniffer> {
        private static final int JOY_TICKS = 80;

        SnifferJoy(final Sniffer sniffer) {
            super(sniffer, JOY_TICKS, JOY_TICKS, 100, 300);
        }

        /** Not while it's already happy, or tempted for real */
        @Override
        protected boolean canStart() {
            return mob.onGround() && !mob.isInWater() && !mob.isTempted()
                && !mob.getBrain().hasMemoryValue(MemoryModuleType.SNIFFER_HAPPY) && !isRunningOwnBehavior();
        }
        @Override
        protected void start() {
            final Brain<Sniffer> brain = mob.getBrain();
            brain.setMemoryWithExpiry(MemoryModuleType.IS_TEMPTED, true, JOY_TICKS);
            // Ends what the sniffer was idly doing, sniffing included; its brain picks something again next tick
            if (mob.level() instanceof ServerLevel level)
                for (final BehaviorControl<? super Sniffer> behavior : List.copyOf(brain.getRunningBehaviors()))
                    if (behavior instanceof GateBehavior<?>)
                        behavior.doStop(level, mob, level.getGameTime());
            mob.transitionTo(Sniffer.State.FEELING_HAPPY);
        }
        /** Settles back down, unless something took over the sniffer meanwhile, such as being tempted for real */
        @Override
        protected void stop() {
            if (isRunning(FollowTemptation.class))
                return;
            mob.getBrain().setMemory(MemoryModuleType.IS_TEMPTED, false);
            if (mob.getBrain().isActive(Activity.IDLE) && !isRunningOwnBehavior())
                mob.transitionTo(Sniffer.State.IDLING);
        }

        /** Whether the sniffer runs one of its own behaviors, such as digging, which show it doing that */
        private boolean isRunningOwnBehavior() {
            for (final BehaviorControl<? super Sniffer> behavior : mob.getBrain().getRunningBehaviors())
                if (behavior.getClass().getEnclosingClass() == SnifferAi.class)
                    return true;
            return false;
        }
    }

    /** Cats sit down, as they do when told to. Not while lying down, which they purr through */
    private static class CatSit extends ListeningReaction<Cat> {
        CatSit(final Cat cat) {
            super(cat, WHILE_LISTENING, WHILE_LISTENING, 20, 20);
        }

        @Override
        protected boolean canStart() {
            return !mob.isInSittingPose() && !mob.isLying() && mob.onGround() && !mob.isInWater();
        }
        @Override
        protected boolean canContinue() {
            return !mob.isInWater();
        }
        @Override
        protected void start() {
            mob.setInSittingPose(true);
        }
        /** Stays sitting if it was told to meanwhile */
        @Override
        protected void stop() {
            if (!mob.isOrderedToSit())
                mob.setInSittingPose(false);
        }
    }

    /**
     * Camels nobody rides sit down, as they do now and then by themselves. If their brain has them stand up meanwhile,
     * they wait a while before sitting down again
     */
    private static class CamelSit extends ListeningReaction<Camel> {
        CamelSit(final Camel camel) {
            super(camel, WHILE_LISTENING, WHILE_LISTENING, 200, 400);
        }

        @Override
        protected boolean canStart() {
            return !mob.isCamelSitting() && !mob.isInPoseTransition() && !mob.isVehicle() && !mob.isPassenger()
                && !mob.isLeashed() && mob.onGround() && !mob.isInWater() && !mob.isPanicking();
        }
        @Override
        protected boolean canContinue() {
            return mob.isCamelSitting();
        }
        @Override
        protected void start() {
            mob.sitDown();
        }
        @Override
        protected void stop() {
            mob.standUp();
        }
    }

    /** Horses nobody rides rear up now and then. They come back down by themselves after a second */
    private static class HorseRear extends ListeningReaction<AbstractHorse> {
        HorseRear(final AbstractHorse horse) {
            super(horse, 20, 20, 200, 400);
        }

        @Override
        protected boolean canStart() {
            return !mob.isVehicle() && !mob.isPassenger() && mob.onGround() && !mob.isEating() && !mob.isStanding();
        }
        @Override
        protected void start() {
            mob.standIfPossible();
            // Llamas can't rear
            final SoundEvent sound = mob.isStanding() ? mob.getAmbientStandSound() : null;
            if (sound != null)
                mob.playSound(sound);
        }
        @Override
        protected void stop() {}
    }

    //#endregion
}
