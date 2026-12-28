package com.stump.songcraft_instruments.entity.performer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * How the allays of an {@link AllayBand} fly to their places in its line-up (see {@link BandLineUp}), wherever their
 * brains would rather take them: mostly as allays fly, pathing there, and steering themselves the last of the way
 * to hold still in their places. One that gets stuck finds its own way there, climbs over what's in its way,
 * and teleports there as a last resort. Server side; each band has its own.
 */
final class BandFlight {

    /** How fast an allay flies to its place: as fast as allays follow their player, to keep up with moving vehicles */
    private static final float PLACE_SPEED = 2.25f;
    /** How many times faster an allay far behind its place may fly to catch up, at most, and from how far, in blocks */
    private static final float MAX_CATCH_UP = 2;
    private static final double CATCH_UP_DISTANCE = 4;
    /**
     * How close to its place an allay flies itself the last of the way rather than path there, in blocks,
     * when nothing is in its way
     */
    private static final double STEER_DISTANCE = 1.5;
    /** How much of the way to its place an allay steering itself goes each tick, and how much of its drift it keeps */
    private static final double STEER = 0.15, DRIFT = 0.5;
    /**
     * How much closer to its place an allay must get to count as getting there, and how far it must fly along a path
     * that reaches its place to count as on its way, in blocks
     */
    private static final double PROGRESS_DISTANCE = 0.5, ON_ITS_WAY_DISTANCE = 1;
    /**
     * How long an allay may go without getting there or being on its way before it climbs over what's in its way,
     * and before it gives up and teleports there; and how long it may take on a detour at most, in ticks
     */
    private static final int CLIMB_TICKS = 40, TELEPORT_TICKS = 20 * 6, MAX_DETOUR_TICKS = 20 * 15;
    /** How high an allay climbs at most to get over what's in its way, in blocks */
    private static final int MAX_CLIMB = 12;
    /**
     * How far behind its place an allay following a moving looper may fall, in blocks, before it teleports there
     * once that lasts a while: it can't keep up with a fast vehicle
     */
    private static final double FAR_BEHIND = 8;
    /** How long it may be that far behind before it teleports, in ticks */
    private static final int FAR_BEHIND_TICKS = 20;
    /**
     * How long after its place last moved an allay following a moving looper paths there as allays do, rather than
     * steering itself in close to hold still, in ticks
     */
    private static final int SETTLE_TICKS = 20;
    /** How many times faster an allay following a moving looper may fly to catch up, at most */
    private static final float MAX_VEHICLE_CATCH_UP = 4;
    /**
     * How far from its place an allay is lost, as one blown or knocked far off, and teleports back at once, in blocks.
     * One that's led on a lead or rides something isn't, and leaves the band once far enough off.
     */
    private static final double LOST_DISTANCE = 16;
    /**
     * How an allay is getting on flying to its place: the place it's flying to, the closest it got to it and when,
     * the shortest way left along a path there it had and the highest it climbed, and when it last bettered either.
     * Flying off and back again isn't getting anywhere.
     */
    private static final class Approach {
        Vec3 target;
        double closest, shortestWay = Double.MAX_VALUE, highest = -Double.MAX_VALUE;
        long since, movedAt, retargetedAt, farSince = -1;
        /** Whether it got nowhere a while, so climbs over what's in its way */
        boolean climbing = false;
        /**
         * The way it found to its place when it got nowhere, block by block, and how far along it it is,
         * and whether it looked for one since it last got closer
         */
        @Nullable List<Vec3> route;
        int routeStep, reroutes;
        boolean routeTried = false;
        /** Until when it doesn't look for a way again, having found none: kept as its place moves too */
        long noRouteUntil = Long.MIN_VALUE;
        /** Whether there's lava about, so it finds its own way there right away, and when it last looked for any */
        boolean nearLava = false;
        long lavaCheckedAt = Long.MIN_VALUE;
        /** The block it was last sent to by its brain and when, or null while it flies itself */
        @Nullable BlockPos walkBlock;
        long walkSetAt;

        Approach(final Vec3 place, final double distance, final long now) {
            target = place;
            closest = distance;
            since = movedAt = now;
            // Settled from the start
            retargetedAt = now - SETTLE_TICKS;
        }
        void gotCloser(final double distance, final long now) {
            closest = distance;
            since = now;
            climbing = false;
            routeTried = false;
        }
        /** Starts over for a place that moved: as when the band grows, or its vehicle moves on */
        void retarget(final Vec3 place, final double distance, final long now) {
            target = place;
            closest = distance;
            retargetedAt = now;
            shortestWay = Double.MAX_VALUE;
            highest = -Double.MAX_VALUE;
            since = movedAt = now;
            climbing = false;
            route = null;
            routeTried = false;
            reroutes = 0;
        }
    }
    private final Map<Allay, Approach> approaches = new HashMap<>();
    /**
     * The game time one of the band's allays last looked for its own way to its place: one at most looks every
     * {@link #ROUTE_INTERVAL_TICKS}
     */
    private long routedAt = -ROUTE_INTERVAL_TICKS;

    /**
     * Has the allay fly to its place, wherever its brain would rather take it (its player, items, a stroll):
     * pathing there from afar, faster the further it has to go, and steering itself in close along a clear way,
     * to hold still right in its place.
     * <p>One that gets nowhere a while, not even along a path that reaches its place, climbs over what's in its way
     * (see {@link #climb}), as over the edge of a stage or a wall. It teleports there if it still gets nowhere, takes
     * too long on a detour, falls far behind a moving looper, or is lost far off.</p>
     * <p>With lava about, it takes its own way from the start, as allays swing wide of the paths they fly.</p>
     * @param vehicle Whether the looper is carried by a vehicle, so its place may move on as it goes
     */
    void flyTo(final Allay allay, final Vec3 place, final long now, final boolean vehicle) {
        flyToward(allay, place, now, vehicle);
        keepOffLava(allay);
    }
    private void flyToward(final Allay allay, final Vec3 place, final long now, final boolean vehicle) {
        final Vec3 position = allay.position();
        final double distance = position.distanceTo(place);
        final Approach approach = approaches.computeIfAbsent(allay, (key) -> new Approach(place, distance, now));
        if (approach.target.distanceTo(place) > PROGRESS_DISTANCE)
            approach.retarget(place, distance, now);
        // Following a looper on the move, it flies as allays do; it holds still in its place once that settles
        final boolean settled = !vehicle || (now - approach.retargetedAt >= SETTLE_TICKS);

        if (settled && (distance <= STEER_DISTANCE)) {
            final Vec3 aim = clearWay(allay, place);
            if (aim != null) {
                // Close by with nothing in the way: it's there, as near as it holds still
                if (aim == place)
                    approach.gotCloser(distance, now);
                steer(allay, aim);
                approach.walkBlock = null;
                return;
            }
        }

        if (distance < approach.closest - PROGRESS_DISTANCE)
            approach.gotCloser(distance, now);
        // On its way along a path that gets there, even if that leads away first, as round a wall or out a door
        final Path path = allay.getNavigation().getPath();
        if ((path != null) && !path.isDone() && path.canReach()) {
            final double way = wayLeft(path, position);
            if (way < approach.shortestWay - ON_ITS_WAY_DISTANCE) {
                approach.shortestWay = way;
                approach.movedAt = now;
            }
        }
        final boolean held = allay.isLeashed() || allay.isPassenger();
        if (vehicle && (distance > FAR_BEHIND)) {
            if (approach.farSince < 0)
                approach.farSince = now;
        } else {
            approach.farSince = -1;
        }
        final long stuckFor = now - Math.max(approach.since, approach.movedAt);
        if (!held && ((stuckFor >= TELEPORT_TICKS) || (now - approach.since >= MAX_DETOUR_TICKS)
                || (distance > LOST_DISTANCE)
                || ((approach.farSince >= 0) && (now - approach.farSince >= FAR_BEHIND_TICKS)))) {
            // No room there, as when something is in the way: it keeps trying
            if (teleport(allay, place)) {
                approach.retarget(place, allay.position().distanceTo(place), now);
                approach.farSince = -1;
                approach.walkBlock = null;
                return;
            }
        }
        // Behind a moving looper its place moves on before a way there is any use
        if (settled && (approach.route == null) && (now >= approach.lavaCheckedAt + LAVA_CHECK_TICKS)) {
            approach.lavaCheckedAt = now;
            approach.nearLava = isLavaIn(allay.level(), new AABB(position, place).inflate(LAVA_CHECK_MARGIN));
        }
        final boolean stuck = stuckFor >= CLIMB_TICKS, nearLava = settled && approach.nearLava;
        // Got nowhere a while: it finds its own way there, as out a door, or else climbs over what's in its way
        if ((stuck || nearLava) && (approach.route == null) && !approach.routeTried && (now >= approach.noRouteUntil)) {
            if (now - routedAt >= ROUTE_INTERVAL_TICKS) {
                routedAt = now;
                approach.routeTried = true;
                approach.route = findRoute(allay, place);
                approach.routeStep = 0;
                if (approach.route == null) {
                    approach.climbing = stuck;
                    approach.noRouteUntil = now + ROUTE_RETRY_TICKS;
                }
            } else if (nearLava) {
                // Another looks for its way first: it waits for its turn where it is
                steer(allay, position);
                approach.walkBlock = null;
                return;
            }
        }
        // Stalled on its way, as caught on a corner: it looks again from where it is
        if ((approach.route != null) && (now - approach.movedAt >= ROUTE_STALL_TICKS)
                && (now - routedAt >= ROUTE_INTERVAL_TICKS)
                && (approach.reroutes++ < MAX_REROUTES)) {
            routedAt = now;
            approach.route = findRoute(allay, place);
            approach.routeStep = 0;
            approach.movedAt = now;
        }
        if (approach.route != null) {
            if (followRoute(allay, approach, now)) {
                approach.walkBlock = null;
                return;
            }
            approach.route = null;
        }

        if (approach.climbing) {
            if (climb(allay, place)) {
                // Climbing higher than it has is getting on its way, but not up and down again under a roof
                if (position.y > approach.highest + PROGRESS_DISTANCE) {
                    approach.highest = position.y;
                    approach.movedAt = now;
                }
            } else {
                // With no way there and nowhere higher to go, it hovers until it teleports, rather than have its brain
                // path there all over again and again
                allay.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                allay.getNavigation().stop();
            }
            approach.walkBlock = null;
            return;
        }
        final Brain<?> brain = allay.getBrain();
        final BlockPos block = BlockPos.containing(place);
        final float speed = PLACE_SPEED
            * (float) Mth.clamp(distance / CATCH_UP_DISTANCE, 1, vehicle ? MAX_VEHICLE_CATCH_UP : MAX_CATCH_UP);
        final boolean headingThere = brain.getMemory(MemoryModuleType.WALK_TARGET)
            .map((target) -> target.getTarget().currentBlockPosition().equals(block))
            .orElse(false);
        // Sent there again at once as its place moves, but once its brain gave up on getting there, only now and then:
        // each try paths all over again
        if (!headingThere && (!block.equals(approach.walkBlock) || (now - approach.walkSetAt >= WALK_RETRY_TICKS))) {
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(block, speed, 0));
            approach.walkBlock = block;
            approach.walkSetAt = now;
        }
    }

    /** How far around the allay and its place it looks for its own way there at most, in blocks, and how many blocks */
    private static final int ROUTE_MARGIN = 12, MAX_ROUTE_BLOCKS = 4000;
    /** How many blocks a place shut in a space may have around it at most, before it's looked for a way to */
    private static final int SHUT_IN_BLOCKS = 400;
    /** How many steps of its way ahead an allay following it cuts straight to, when nothing is in the way */
    private static final int ROUTE_LOOK_AHEAD = 6;
    /** How long an allay may get no further along its way before it looks again, in ticks, and how often at most */
    private static final int ROUTE_STALL_TICKS = 30, MAX_REROUTES = 3;
    /** How often at most one of a band's allays looks for its own way, in ticks: looking takes a while */
    private static final int ROUTE_INTERVAL_TICKS = 5;
    /** How long an allay that found no way to its place waits before it looks again, in ticks */
    private static final int ROUTE_RETRY_TICKS = 20 * 10;
    /** How often an allay looks for lava on its way, in ticks, and how far around, in blocks */
    private static final int LAVA_CHECK_TICKS = 20, LAVA_CHECK_MARGIN = 3;
    /**
     * How near lava an allay may get, in blocks, and how many ticks ahead it's kept from flying into any: allays take
     * a while to turn. Its place is further from any (see {@link BandLineUp})
     */
    private static final double LAVA_DISTANCE = 0.15, LAVA_LOOK_AHEAD = 3;
    /** How fast an allay is pushed away from lava it's too near to, in blocks a tick */
    private static final double LAVA_PUSH = 0.1;
    /** How long an allay whose brain gave up on getting to its place waits before it's sent there again, in ticks */
    private static final int WALK_RETRY_TICKS = 20;

    /**
     * @return A way for the allay to its place through blocks it can fly through, block by block, from one next to it
     * it can fly straight to (not through the block it's in, which may be half taken, as by a glass pane): the
     * shortest there is near them, found heading toward its place first; or null if there's none
     */
    private static @Nullable List<Vec3> findRoute(final Allay allay, final Vec3 place) {
        final Level level = allay.level();
        final BlockPos start = allay.blockPosition(), goal = BlockPos.containing(place);
        final int minX = Math.min(start.getX(), goal.getX()) - ROUTE_MARGIN,
            maxX = Math.max(start.getX(), goal.getX()) + ROUTE_MARGIN,
            minY = Math.min(start.getY(), goal.getY()) - ROUTE_MARGIN / 2,
            maxY = Math.max(start.getY(), goal.getY()) + ROUTE_MARGIN,
            minZ = Math.min(start.getZ(), goal.getZ()) - ROUTE_MARGIN,
            maxZ = Math.max(start.getZ(), goal.getZ()) + ROUTE_MARGIN;
        // A*: blocks by how far they are along the way plus how far they still are from its place, at least
        final Map<Long, Boolean> openAir = new HashMap<>();
        final List<BlockPos> starts = new ArrayList<>();
        final AABB box = allay.getBoundingBox();
        for (final BlockPos near : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(1, 1, 1)))
            if (level.isLoaded(near) && isClear(allay, box, routeStep(near).subtract(allay.position())))
                starts.add(near.immutable());
        // Shut in where the allay isn't, as in a closed room: there's no way, without looking all around for one
        if (isShutIn(level, openAir, goal, starts))
            return null;
        final Map<Long, Long> cameFrom = new HashMap<>();
        final Map<Long, Integer> stepsTo = new HashMap<>();
        final PriorityQueue<long[]> open = new PriorityQueue<>(Comparator.comparingLong((long[] entry) -> entry[1]));
        for (final BlockPos near : starts) {
            cameFrom.put(near.asLong(), NO_STEP);
            stepsTo.put(near.asLong(), 1);
            open.add(new long[] {near.asLong(), 1 + near.distManhattan(goal)});
        }
        while (!open.isEmpty() && (stepsTo.size() < MAX_ROUTE_BLOCKS)) {
            final long[] entry = open.poll();
            final BlockPos at = BlockPos.of(entry[0]);
            final int steps = stepsTo.get(entry[0]);
            // Already reached a shorter way since it was queued
            if (entry[1] > steps + at.distManhattan(goal))
                continue;
            if (at.equals(goal)) {
                final List<Vec3> route = new ArrayList<>();
                for (long step = goal.asLong(); step != NO_STEP; step = cameFrom.get(step))
                    route.add(0, routeStep(BlockPos.of(step)));
                route.add(place);
                return route;
            }
            final AABB here = EntityType.ALLAY.getDimensions().makeBoundingBox(routeStep(at));
            for (final Direction direction : Direction.values()) {
                final BlockPos next = at.relative(direction);
                final Integer known = stepsTo.get(next.asLong());
                if ((next.getX() < minX) || (next.getX() > maxX) || (next.getY() < minY) || (next.getY() > maxY)
                        || (next.getZ() < minZ) || (next.getZ() > maxZ) || ((known != null) && (known <= steps + 1))
                        || !canFlyBetween(level, openAir, at, here, direction, next))
                    continue;
                cameFrom.put(next.asLong(), at.asLong());
                stepsTo.put(next.asLong(), steps + 1);
                open.add(new long[] {next.asLong(), steps + 1 + next.distManhattan(goal)});
            }
        }
        return null;
    }
    /**
     * @return Whether the place is shut in a small space, as a closed room, that none of the blocks the allay can start
     * its way from are in: all the blocks it can be flown to from are fewer than {@link #SHUT_IN_BLOCKS}
     */
    private static boolean isShutIn(final Level level, final Map<Long, Boolean> openAir, final BlockPos goal,
                                    final List<BlockPos> starts) {
        final Set<Long> reached = new HashSet<>();
        final ArrayDeque<BlockPos> open = new ArrayDeque<>();
        reached.add(goal.asLong());
        open.add(goal);
        while (!open.isEmpty()) {
            if (reached.size() >= SHUT_IN_BLOCKS)
                return false;
            final BlockPos at = open.poll();
            final AABB here = EntityType.ALLAY.getDimensions().makeBoundingBox(routeStep(at));
            for (final Direction direction : Direction.values()) {
                final BlockPos next = at.relative(direction);
                if (!reached.contains(next.asLong()) && canFlyBetween(level, openAir, at, here, direction, next)) {
                    reached.add(next.asLong());
                    open.add(next);
                }
            }
        }
        return starts.stream().noneMatch((near) -> reached.contains(near.asLong()));
    }

    /** Marks a block a way starts from */
    private static final long NO_STEP = Long.MIN_VALUE;
    /**
     * @return Whether an allay can fly from one block to the next, its box in the middle of them: nothing is in its way,
     * as a fence or a wall reaching up into the block, or a pane, and there's no lava. Quick between blocks of open
     * air, which most are; only near blocks is its whole way checked.
     */
    static boolean canFlyBetween(final Level level, final Map<Long, Boolean> openAir, final BlockPos at,
                                 final AABB from, final Direction direction, final BlockPos to) {
        if (!level.isLoaded(to) || level.getFluidState(to).is(FluidTags.LAVA))
            return false;
        return (openAir.computeIfAbsent(at.asLong(), (key) -> isOpenAir(level, at))
                && openAir.computeIfAbsent(to.asLong(), (key) -> isOpenAir(level, to)))
            || level.noCollision(from.expandTowards(Vec3.atLowerCornerOf(direction.getNormal())));
    }
    /** @return Whether nothing takes up any of the block, not even a fence or wall below reaching up into it */
    private static boolean isOpenAir(final Level level, final BlockPos pos) {
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
            return false;
        final BlockPos below = pos.below();
        final VoxelShape under = level.getBlockState(below).getCollisionShape(level, below);
        return under.isEmpty() || (under.max(Direction.Axis.Y) <= 1);
    }
    /** @return Where in the block an allay flies through it, its box in the middle of the block */
    static Vec3 routeStep(final BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0, 0.2, 0);
    }

    /**
     * Has the allay fly along the way it found, cutting straight to the furthest of the next few steps that
     * nothing is in the way of
     * @return Whether it's still on its way, rather than at its end
     */
    private static boolean followRoute(final Allay allay, final Approach approach, final long now) {
        final List<Vec3> route = approach.route;
        final Vec3 position = allay.position();
        while ((approach.routeStep < route.size()) && (position.distanceTo(route.get(approach.routeStep)) < 0.5)) {
            approach.routeStep++;
            approach.movedAt = now;
        }
        if (approach.routeStep >= route.size())
            return false;
        final AABB box = allay.getBoundingBox();
        Vec3 aim = route.get(approach.routeStep);
        final int furthest = Math.min(route.size() - 1, approach.routeStep + ROUTE_LOOK_AHEAD);
        for (int step = furthest; step > approach.routeStep; step--) {
            if (isClear(allay, box, route.get(step).subtract(position))) {
                // Cut straight there: the steps before it are as good as done
                aim = route.get(step);
                if (step - 1 > approach.routeStep) {
                    approach.routeStep = step - 1;
                    approach.movedAt = now;
                }
                break;
            }
        }
        steer(allay, aim);
        return true;
    }

    /**
     * Has an allay that got stuck climb over what's in its way: straight to its place, or round a corner, as soon
     * as its way there is clear (see {@link #clearWay}), or else a block up, never further than {@link #MAX_CLIMB}
     * above its place
     * @return Whether it could
     */
    private static boolean climb(final Allay allay, final Vec3 place) {
        final Vec3 aim = clearWay(allay, place);
        if (aim != null) {
            steer(allay, aim);
            return true;
        }
        final Vec3 position = allay.position();
        if ((position.y + 1 > place.y + MAX_CLIMB) || !isClear(allay, allay.getBoundingBox(), new Vec3(0, 1, 0)))
            return false;
        steer(allay, position.add(0, 1, 0));
        return true;
    }

    /** @return How far the allay has left to go along the path, through the nodes it has yet to reach */
    private static double wayLeft(final Path path, final Vec3 position) {
        double way = 0;
        Vec3 from = position;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            final Vec3 node = Vec3.atBottomCenterOf(path.getNodePos(i));
            way += from.distanceTo(node);
            from = node;
        }
        return way;
    }

    /**
     * @return Where the allay can fly straight to on its way to its place without running into anything: its place,
     * or else the corner of an up or down and then across way, or of an across and then up or down way;
     * null if neither is clear
     */
    private static @Nullable Vec3 clearWay(final Allay allay, final Vec3 place) {
        final AABB box = allay.getBoundingBox();
        final Vec3 position = allay.position(), way = place.subtract(position);
        if (isClear(allay, box, way))
            return place;
        final Vec3 upOrDown = new Vec3(0, way.y, 0), across = new Vec3(way.x, 0, way.z);
        if (isClear(allay, box, upOrDown) && isClear(allay, box.move(upOrDown), across))
            return position.add(upOrDown);
        if (isClear(allay, box, across) && isClear(allay, box.move(across), upOrDown))
            return position.add(across);
        return null;
    }
    /**
     * @return Whether the box can move the given way without running into anything, or into lava. An allay in lava
     * already may fly through it, to get out
     */
    private static boolean isClear(final Allay allay, final AABB box, final Vec3 way) {
        final AABB through = box.expandTowards(way);
        return allay.level().noCollision(allay, through) && (allay.isInLava() || !isLavaIn(allay.level(), through));
    }
    /**
     * Keeps an allay from flying into lava, whatever has it fly there: it loses its speed toward the lava, but slides
     * along it, and is pushed off when too near
     */
    private static void keepOffLava(final Allay allay) {
        final Level level = allay.level();
        final AABB box = allay.getBoundingBox().inflate(LAVA_DISTANCE);
        Vec3 speed = allay.getDeltaMovement();
        if (!isLavaIn(level, box.expandTowards(speed.scale(LAVA_LOOK_AHEAD))))
            return;

        if (isLavaIn(level, box)) {
            // Away from the sides it's on, and up out of any it's in
            for (final Direction direction : Direction.values()) {
                final Vec3 way = Vec3.atLowerCornerOf(direction.getNormal());
                if (!isLavaIn(level, allay.getBoundingBox().deflate(LAVA_DISTANCE / 2).move(way.scale(LAVA_DISTANCE * 2))))
                    continue;
                final double toward = speed.dot(way);
                speed = speed.subtract(way.scale(Math.max(0, toward) + LAVA_PUSH));
            }
            if (allay.isInLava())
                speed = new Vec3(speed.x, Math.max(speed.y, 2 * LAVA_PUSH), speed.z);
        } else {
            // One way after the other, each from where the others take it
            Vec3 clear = Vec3.ZERO;
            for (final Vec3 part : new Vec3[] {new Vec3(0, speed.y, 0), new Vec3(speed.x, 0, 0), new Vec3(0, 0, speed.z)})
                if (!isLavaIn(level, box.expandTowards(clear.add(part).scale(LAVA_LOOK_AHEAD))))
                    clear = clear.add(part);
            speed = clear;
        }
        allay.setDeltaMovement(speed);
    }
    /** @return Whether there's lava in any block the box is in. Blocks that aren't loaded aren't looked at */
    static boolean isLavaIn(final Level level, final AABB box) {
        return level.getBlockStatesIfLoaded(box).anyMatch((state) -> state.getFluidState().is(FluidTags.LAVA));
    }

    /** Has the allay fly itself toward the point, rather than path there */
    private static void steer(final Allay allay, final Vec3 aim) {
        allay.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        allay.getNavigation().stop();
        Vec3 pull = aim.subtract(allay.position());
        if (pull.length() > STEER_DISTANCE)
            pull = pull.normalize().scale(STEER_DISTANCE);
        allay.setDeltaMovement(allay.getDeltaMovement().scale(DRIFT).add(pull.scale(STEER)));
    }

    /**
     * Teleports an allay that can't get to its place there, in a puff of smoke, if there's room for it
     * @return Whether it did
     */
    private static boolean teleport(final Allay allay, final Vec3 place) {
        if (!(allay.level() instanceof ServerLevel level)
                || !level.noCollision(allay, allay.getType().getDimensions().makeBoundingBox(place)))
            return false;
        level.sendParticles(ParticleTypes.POOF, allay.getX(), allay.getY(0.5), allay.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
        allay.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        allay.getNavigation().stop();
        allay.teleportTo(place.x, place.y, place.z);
        allay.setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.POOF, place.x, allay.getY(0.5), place.z, 6, 0.15, 0.15, 0.15, 0.02);
        return true;
    }

    /** Has the band forget how the allay was getting on, as it leaves the band */
    void forget(final Allay allay) {
        approaches.remove(allay);
    }
    void clear() {
        approaches.clear();
    }
}
