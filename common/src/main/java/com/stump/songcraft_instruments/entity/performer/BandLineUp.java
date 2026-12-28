package com.stump.songcraft_instruments.entity.performer;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperPlayback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the allays of an {@link AllayBand} hover while they play: lined up in a pyramid in front of the looper,
 * making room as a whole where blocks are in the way (see {@link #layOut}). Server side; each band has its own.
 */
final class BandLineUp {

    /** How far in front of the looper the middle of the band is, and how far apart its allays are across, in blocks */
    private static final double FRONT_DISTANCE = 3, SPACING = 1.5;
    /** How much further back each allay out from the middle of its row is than the one inside it, in blocks */
    private static final double STEP_BACK = 0.75;
    /** How high above the looper's base the band hovers, in blocks */
    private static final double HEIGHT = 1.5;
    /**
     * The most allays in the bottom row. A bigger band stacks into a pyramid, each row a step up and back from
     * the one below, like risers ({@link #ROW_HEIGHT}, {@link #RISER_BACK}, in blocks)
     */
    private static final int MAX_BASE = 6;
    private static final double ROW_HEIGHT = 1, RISER_BACK = 0.5;
    /** How far back each row of a band that can't stack up is from the one in front of it, in blocks */
    private static final double DEPTH_SPACING = 1.25;
    /**
     * How high the whole band may be lifted to find room, as onto a stage, how far it may be lowered, as under a low
     * ceiling, and in what steps, in blocks
     */
    private static final double MAX_LIFT = 5, MAX_LOWERING = 1, LIFT_STEP = 0.5;
    /** How far to either side the whole band may move to find room, as beside a wall, and in what steps, in blocks */
    private static final double MAX_SHIFT = 4, SHIFT_STEP = 0.5;
    /**
     * What each way of making room costs, against the others: a block up or down, a place less in the bottom row,
     * lining up behind the looper, rows one behind the other rather than stacked up, a block closer to the looper
     * or further from it, a block to the side, and lining up in another space than the looper's (see {@link #spaces})
     */
    private static final double LIFT_COST = 1, NARROWING_COST = 0.75, BEHIND_COST = 4.5, DEEP_COST = 2,
        MOVE_COST = 1, SHIFT_COST = 1, OTHER_SPACE_COST = 2;
    /** The most a way of making room may cost: worse ones aren't looked at, as there are very many */
    private static final double MAX_COST = 9;
    /**
     * How far in front of the looper the middle of the band may be, in blocks: closer as in a small room, or further as
     * past a wall right in front of the looper
     */
    private static final double[] FRONT_DISTANCES = {FRONT_DISTANCE, 3.5, 2.25, 4, 1.5};
    /**
     * How often the band looks whether its places are still free, and its usual ones again, in ticks, and how often at
     * most while the looper moves, as on a vehicle. How often it looks for the best way to line up again if they are,
     * which takes longer, if nothing else made it, is {@link #SEARCH_TICKS}, or {@link #ARRANGE_TICKS} while it moves
     */
    private static final int ARRANGE_TICKS = 20, MOVING_ARRANGE_TICKS = 5, SEARCH_TICKS = 100;
    /** How close to each other two allays' places may be, in blocks */
    private static final double MIN_GAP = 1;
    /**
     * How much longer than the straight way there an allay's way to a block may be for the block to be in the same space
     * as where it comes from, and how far off the looper such a block may be: across, up and down, in blocks
     */
    private static final int MAX_DETOUR = 4, SPACE_REACH = 8, SPACE_REACH_UP = 9, SPACE_REACH_DOWN = 2;

    /**
     * A place in the line-up
     * @param across How far across from the middle it is, in places
     * @param row Which row it's in: from the bottom, or from the front in a band whose rows are one behind the other
     */
    private record Slot(double across, int row) {}

    /**
     * A way of lining the band up
     * @param base How many allays its bottom (or front) row has
     * @param lift How much higher than usual it hovers, in blocks, less than 0 for lower
     * @param behind Whether it's at the looper's back rather than in front of it
     * @param deep Whether its rows are one behind the other, as a band with no room to stack up has them
     * @param front How far from the looper the middle of its bottom row is, in blocks: less in a small room
     * @param shift How far to the side it is, in blocks, less than 0 to the other side
     */
    private record Arrangement(int base, double lift, boolean behind, boolean deep, double front, double shift) {
        double cost(final int count) {
            return Math.abs(lift) * LIFT_COST + (Math.min(MAX_BASE, count) - base) * NARROWING_COST
                + (behind ? BEHIND_COST : 0) + (deep ? DEEP_COST : 0) + Math.abs(FRONT_DISTANCE - front) * MOVE_COST
                + Math.abs(shift) * SHIFT_COST;
        }
        /** @return How the band lines up when nothing is in its way */
        static Arrangement usual(final int count) {
            return new Arrangement(Math.min(MAX_BASE, count), 0, false, false, FRONT_DISTANCE, 0);
        }
    }

    private final LooperPlayback playback;
    /** The places of the allays, as last worked out */
    private final Map<Allay, Vec3> places = new HashMap<>();
    /**
     * The way the band lines up, and the places of those of its allays it has no room for there; when it was worked
     * out, and for how many allays, where the looper was and which way it faced
     */
    private @Nullable Arrangement arrangement;
    private List<Slot> slots = List.of();
    private final Map<Integer, Vec3> standIns = new HashMap<>();
    /** Whether the way it lines up has room for all its allays */
    private boolean roomForAll = true;
    private long arrangedAt = Long.MIN_VALUE, searchedAt = Long.MIN_VALUE;
    private int arrangedCount = -1;
    private @Nullable BlockPos arrangedPos;
    private @Nullable Direction arrangedFacing;

    BandLineUp(final LooperPlayback playback) {
        this.playback = playback;
    }

    /** @return Where the allay hovers, as last worked out (see {@link #layOut}), or null if it isn't in the line-up */
    @Nullable Vec3 placeOf(final Allay allay) {
        return places.get(allay);
    }

    /**
     * Works out where the allays in the line, in the order they joined, hover: in an arc in front of the looper, across
     * the way it faces, with up to {@link #MAX_BASE} in the bottom row and the rest stacking into a pyramid above, each
     * allay of a row above between two of the row below. The middle one or two of a row are the furthest forward, and
     * each allay out from them a step further back; the allays take them bottom to top and middle out, in the order
     * they joined.
     * <p>That's where they hover whenever those places are free, whatever is around the looper itself, as when it's built
     * into a wall or a floor. Where blocks are in the way of the places, the whole band makes room (see {@link #arrange}).
     * The band looks again for room now and then, and as soon as its size or the way the looper faces changes.</p>
     */
    void layOut(final Level level, final List<Allay> line, final long now) {
        places.clear();
        final int count = line.size();
        if (count == 0)
            return;

        final BlockPos looperPos = playback.host().getSoundPos();
        final boolean moved = !looperPos.equals(arrangedPos);
        final boolean changed = (arrangement == null) || (count != arrangedCount)
            || (playback.host().getBandFacing() != arrangedFacing);
        if (changed || (now - arrangedAt >= (moved ? MOVING_ARRANGE_TICKS : ARRANGE_TICKS))) {
            arrangedAt = now;
            arrangedCount = count;
            arrangedPos = looperPos.immutable();
            arrangedFacing = playback.host().getBandFacing();
            if (arrange(level, count, changed || (now - searchedAt >= (moved ? ARRANGE_TICKS : SEARCH_TICKS))))
                searchedAt = now;
        }

        for (int i = 0; i < count; i++) {
            final Vec3 standIn = standIns.get(i);
            // No room anywhere: it hovers where it is
            places.put(line.get(i), (standIn != null) ? standIn
                : standIns.containsKey(i) ? line.get(i).position() : position(slots.get(i), arrangement));
        }
    }

    /**
     * Picks the way the band lines up: as usual if all its places there are free, or else the cheapest (see
     * {@link Arrangement#cost}) that has room for every allay in one space (see {@link #spaces}).
     * The band may be lifted, as onto a stage, moved to the side, as beside a wall, its bottom row narrowed, as in
     * a corridor, all at once, or it may line up behind the looper, or with its rows one behind the other, as under
     * a low ceiling. If no way has room for all, it takes the one with room for the most, and those it has no room for
     * take the free places nearest theirs around the looper, or hover where they are if there are none.
     * @param search Whether to look for the best way again even if there's still room the way it lines up now
     * @return Whether it looked for one
     */
    private boolean arrange(final Level level, final int count, final boolean search) {
        final Arrangement usual = Arrangement.usual(count);
        final List<Slot> usualSlots = layout(count, usual.base(), usual.deep());
        final List<Vec3> free = new ArrayList<>();
        for (final Slot slot : usualSlots) {
            final Vec3 place = position(slot, usual);
            if (isFree(level, place))
                free.add(place);
        }
        if (free.size() == count) {
            arrangement = usual;
            slots = usualSlots;
            standIns.clear();
            roomForAll = true;
            return false;
        }
        // It keeps to the way it lines up now while that has room. With no room for all, only a search finds any
        if (!search && (!roomForAll || slots.stream().allMatch((slot) -> isFree(level, position(slot, arrangement)))))
            return false;

        Fit best = new Fit(usual, usualSlots, 0, 0, null);
        for (final Space space : spaces(level, usual, usualSlots, free)) {
            final double maxCost = (best.room() == count) ? best.cost() - space.cost() : Double.MAX_VALUE;
            final Fit fit = fit(level, count, space, maxCost);
            if ((fit != null) && (fit.room() > best.room() || (fit.room() == count)))
                best = fit;
        }
        arrangement = best.way();
        slots = best.slots();
        standIns.clear();
        roomForAll = best.room() == count;
        if (!roomForAll)
            findStandIns(level, best);
        return true;
    }

    /**
     * A way to line up in a space
     * @param room How many allays it has room for
     * @param cost What it costs, the space's own cost included
     * @param space The space, or null if there's none
     */
    private record Fit(Arrangement way, List<Slot> slots, int room, double cost, @Nullable Space space) {}

    /**
     * @return The cheapest way that has room for every allay in the space, or if none has, the one with room for the most.
     * Null if there's none that costs less than {@code maxCost}
     */
    private @Nullable Fit fit(final Level level, final int count, final Space space, final double maxCost) {
        final Map<Integer, List<Slot>> layouts = new HashMap<>();
        Fit best = null;
        for (final Arrangement way : WAYS.computeIfAbsent(count, BandLineUp::ways)) {
            final double cost = way.cost(count);
            if (cost >= maxCost)
                break;
            final List<Slot> layout = layouts.computeIfAbsent(way.deep() ? -way.base() : way.base(),
                (key) -> layout(count, way.base(), way.deep()));
            final int mostRoom = (best == null) ? 0 : best.room();
            int room = 0;
            for (int i = 0; i < count; i++) {
                if (space.hasRoom(level, position(layout.get(i), way)))
                    room++;
                // It can't have room for more than the best so far any more
                else if (room + (count - 1 - i) <= mostRoom)
                    break;
            }
            if (room > mostRoom)
                best = new Fit(way, layout, room, cost + space.cost(), space);
            if (room == count)
                break;
        }
        return best;
    }

    /** Finds free places around the looper for the allays the band has no room for the way it lines up */
    private void findStandIns(final Level level, final Fit fit) {
        final List<Vec3> taken = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            final Vec3 place = position(slots.get(i), arrangement);
            if ((fit.space() != null) && fit.space().hasRoom(level, place))
                taken.add(place);
            else
                // Nowhere to go so far: it hovers where it is
                standIns.put(i, null);
        }
        if (fit.space() == null)
            return;

        final Vec3 looper = Vec3.atBottomCenterOf(playback.host().getSoundPos());
        final List<Vec3> spots = new ArrayList<>();
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (double y = HEIGHT - MAX_LOWERING; y <= HEIGHT + MAX_LIFT; y += LIFT_STEP)
                    if ((x != 0) || (z != 0))
                        spots.add(looper.add(x, y, z));
        // In the order they joined
        for (final int i : standIns.keySet().stream().sorted().toList()) {
            final Vec3 wanted = position(slots.get(i), arrangement);
            spots.sort(Comparator.comparingDouble((spot) -> spot.distanceToSqr(wanted)));
            // The nearest that's far enough from the others and has room, looking only as far as it must
            for (final Vec3 spot : spots) {
                if (taken.stream().allMatch((other) -> other.distanceTo(spot) >= MIN_GAP)
                        && fit.space().hasRoom(level, spot)) {
                    standIns.put(i, spot);
                    taken.add(spot);
                    break;
                }
            }
        }
    }

    /** The ways a band of each size may line up, cheapest first */
    private static final Map<Integer, List<Arrangement>> WAYS = new ConcurrentHashMap<>();
    private static List<Arrangement> ways(final int count) {
        final List<Arrangement> ways = new ArrayList<>();
        for (double shift = 0; shift <= MAX_SHIFT; shift += SHIFT_STEP)
            for (final boolean deep : new boolean[] {false, true})
                for (final boolean behind : new boolean[] {false, true})
                    for (int base = Math.min(MAX_BASE, count); base >= 1; base--)
                        for (double lift = 0; lift <= MAX_LIFT; lift += LIFT_STEP)
                            for (final double front : FRONT_DISTANCES) {
                                // A band one deep is the same stacked or not
                                if (deep && (base >= count))
                                    continue;
                                ways.add(new Arrangement(base, lift, behind, deep, front, shift));
                                if (shift > 0)
                                    ways.add(new Arrangement(base, lift, behind, deep, front, -shift));
                                else if ((lift > 0) && (lift <= MAX_LOWERING))
                                    ways.add(new Arrangement(base, -lift, behind, deep, front, 0));
                            }
        ways.removeIf((way) -> way.cost(count) > MAX_COST);
        // Of ways that cost the same, those that move the band the least to the side come first
        ways.sort(Comparator.comparingDouble((way) -> way.cost(count)));
        return List.copyOf(ways);
    }

    /**
     * @return Whether an allay can hover in the place: nothing takes it up, and there's no lava in it or right below.
     * A place in a chunk that isn't loaded isn't free, so no chunk is loaded to look
     */
    private static boolean isFree(final Level level, final Vec3 place) {
        if (!level.isLoaded(BlockPos.containing(place)))
            return false;
        final AABB box = EntityType.ALLAY.getDimensions().makeBoundingBox(place);
        return level.noCollision(box) && !BandFlight.isLavaIn(level,
            box.expandTowards(0, -LAVA_CLEARANCE, 0).inflate(LAVA_SIDE_CLEARANCE, 0, LAVA_SIDE_CLEARANCE));
    }
    /** How far above lava an allay hovers at least, in blocks: allays dip on their way, so any less gets them burnt */
    private static final double LAVA_CLEARANCE = 1;
    /** How far beside lava an allay hovers at least, in blocks */
    private static final double LAVA_SIDE_CLEARANCE = 0.3;

    /**
     * A space the band may make room in
     * @param blocks The blocks in it, and how many blocks an allay's way there is
     * @param cost What lining up in it costs, on top of the way the band does
     * @param room Whether places have room for an allay and are in the space, as looked at so far: many ways to line up
     *             share places
     */
    private record Space(Map<Long, Integer> blocks, double cost, Map<Vec3, Boolean> room) {
        boolean hasRoom(final Level level, final Vec3 place) {
            return room.computeIfAbsent(place, (key) -> isFree(level, place) && contains(place));
        }
        private boolean contains(final Vec3 place) {
            final AABB box = EntityType.ALLAY.getDimensions().makeBoundingBox(place);
            // Any block it's partly in will do: another may be half taken, as by a slab it hovers over
            for (final BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                    BlockPos.containing(box.maxX, box.maxY, box.maxZ)))
                if (blocks.containsKey(pos.asLong()))
                    return true;
            return false;
        }
    }

    /**
     * @param free The band's usual places that are free, if any, in order
     * @return The spaces the band may make room in: the one the looper is in, and the one its usual places are in, or
     * above them, as on a stage the looper is built into; or just the one if they're the same. Keeping to one keeps
     * the band together, rather than half of it on the floor above or the other side of a wall. Something small in
     * between, as a pillar or a fence, doesn't part a space. With no way out of either, there are none.
     */
    private List<Space> spaces(final Level level, final Arrangement usual, final List<Slot> usualSlots,
                               final List<Vec3> free) {
        Vec3 stage = free.isEmpty() ? null : free.get(0);
        for (double lift = LIFT_STEP; (stage == null) && (lift <= MAX_LIFT); lift += LIFT_STEP) {
            final Vec3 above = position(usualSlots.get(0), usual).add(0, lift, 0);
            if (isFree(level, above))
                stage = above;
        }

        final Map<Long, Boolean> openAir = new HashMap<>();
        final BlockPos looper = playback.host().getSoundPos();
        final Map<Long, Integer> around = blocksFrom(level, openAir, looper, looper);
        final Map<Long, Integer> onStage = (stage == null) ? Map.of()
            : blocksFrom(level, openAir, looper, BlockPos.containing(stage));
        final List<Space> spaces = new ArrayList<>();
        if (onStage.keySet().stream().anyMatch(around::containsKey)) {
            // Each reaches only so far out of the way, so together they reach further
            onStage.forEach(around::putIfAbsent);
        } else if (!onStage.isEmpty()) {
            spaces.add(new Space(onStage, OTHER_SPACE_COST, new HashMap<>()));
        }
        if (!around.isEmpty())
            spaces.add(0, new Space(around, 0, new HashMap<>()));
        return spaces;
    }
    /**
     * @return The blocks an allay can fly to from the given one without going far out of its way ({@link #MAX_DETOUR}),
     * and how many blocks its way there is. If there's no room in the block itself, as in the looper's, from those next
     * to it
     */
    private static Map<Long, Integer> blocksFrom(final Level level, final Map<Long, Boolean> openAir, final BlockPos looper,
                                                 final BlockPos from) {
        final Map<Long, Integer> steps = new HashMap<>();
        final ArrayDeque<BlockPos> open = new ArrayDeque<>();
        if (isFree(level, BandFlight.routeStep(from))) {
            steps.put(from.asLong(), 0);
            open.add(from);
        } else {
            for (final Direction direction : Direction.values()) {
                final BlockPos next = from.relative(direction);
                if (isFree(level, BandFlight.routeStep(next))) {
                    steps.put(next.asLong(), 1);
                    open.add(next);
                }
            }
        }
        while (!open.isEmpty()) {
            final BlockPos at = open.poll();
            final int next = steps.get(at.asLong()) + 1;
            final AABB here = EntityType.ALLAY.getDimensions().makeBoundingBox(BandFlight.routeStep(at));
            for (final Direction direction : Direction.values()) {
                final BlockPos to = at.relative(direction);
                if (!isWithinReach(to, looper) || steps.containsKey(to.asLong())
                        || (next > to.distManhattan(from) + MAX_DETOUR)
                        || !BandFlight.canFlyBetween(level, openAir, at, here, direction, to))
                    continue;
                steps.put(to.asLong(), next);
                open.add(to);
            }
        }
        return steps;
    }
    private static boolean isWithinReach(final BlockPos pos, final BlockPos looper) {
        final int up = pos.getY() - looper.getY();
        return (Math.abs(pos.getX() - looper.getX()) <= SPACE_REACH) && (Math.abs(pos.getZ() - looper.getZ()) <= SPACE_REACH)
            && (up <= SPACE_REACH_UP) && (up >= -SPACE_REACH_DOWN);
    }

    /** @return Where the place of the band lined up this way is */
    private Vec3 position(final Slot slot, final Arrangement way) {
        final Vec3 looper = Vec3.atBottomCenterOf(playback.host().getSoundPos());
        final Direction facing = playback.host().getBandFacing();
        final Vec3 forward = Vec3.atLowerCornerOf(facing.getNormal()),
            side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        // 0 for the middle one or two of a row, 1 for those next to them, and so on
        final int stepsOut = (int) Math.abs(slot.across());
        final double ahead = way.front() - stepsOut * STEP_BACK
            - slot.row() * (way.deep() ? DEPTH_SPACING : RISER_BACK);
        final double height = HEIGHT + way.lift() + (way.deep() ? 0 : slot.row() * ROW_HEIGHT);
        return looper.add(forward.scale(way.behind() ? -ahead : ahead)).add(side.scale(slot.across() * SPACING + way.shift()))
            .add(0, height, 0);
    }

    /**
     * @param count How many allays the band has
     * @param base How many allays its bottom row has, at most {@code count}
     * @return The band's places, in the order the allays take them: bottom to top, and middle out.
     * The rows stack into a pyramid, each a place narrower than the one below, its places between those below,
     * and each kept symmetrical: a row that can't be is left a place short, that place going to the middle of the row
     * above, and one allay alone in the row above the full ones tops it off in the middle. A row that would have
     * a hole in its middle is left a place short too, but for two allays, who go to either side of it.
     * A band too big for a pyramid on its bottom row stacks rows that are a place narrower by turns, like bricks.
     * @param brick Whether the rows are a place narrower by turns whatever the size, as for a band whose rows are
     * one behind the other
     */
    private static List<Slot> layout(final int count, final int base, final boolean brick) {
        final boolean pyramid = !brick && (count <= base * (base + 1) / 2);
        final List<Slot> slots = new ArrayList<>(count);
        int remaining = count;
        for (int row = 0; remaining > 0; row++) {
            final int width = Math.max(1, pyramid ? base - row : base - row % 2);
            int taken = Math.min(remaining, width);
            // An odd number of places can't be picked symmetrically from an even number
            if ((taken < width) && (width % 2 == 0) && (taken % 2 == 1)) {
                if (taken == 1) {
                    slots.add(new Slot(0, row));
                    break;
                }
                taken--;
            }
            // An even number from an odd number leaves a hole in the middle: fine for two, but more look gap-toothed
            else if ((taken < width) && (width % 2 == 1) && (taken % 2 == 0) && (taken > 2)) {
                taken--;
            }
            for (final double across : pick(width, taken))
                slots.add(new Slot(across, row));
            remaining -= taken;
        }
        return slots;
    }

    /**
     * @param width How many places the row has room for
     * @param taken How many of them are taken: all, or a number that can be picked symmetrically
     * @return How far across from the row's middle the taken places are, in places, middle out: the middle first, then
     * out to the right and left by turns. The middle ones are taken, leaving out the very middle when it must be
     * to keep them symmetrical
     */
    private static List<Double> pick(final int width, final int taken) {
        final double middle = (width - 1) / 2.0;
        final List<Double> columns = new ArrayList<>(taken);
        if ((width - taken) % 2 == 0) {
            for (int i = (width - taken) / 2; i < (width + taken) / 2; i++)
                columns.add(i - middle);
        } else {
            // An odd width: the middle ones around the very middle, without it
            for (int i = (width - taken - 1) / 2; i < (width + taken + 1) / 2; i++)
                if (i != middle)
                    columns.add(i - middle);
        }
        // Nearest the middle first; of two as near, the one to the right (further across) first
        columns.sort(Comparator.<Double>comparingDouble(Math::abs).thenComparing(Comparator.reverseOrder()));
        return columns;
    }
}
