package com.stump.songcraft_instruments.entity;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperPlayback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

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
    /** How high the whole band may be lifted to find room, as onto a stage, and in what steps, in blocks */
    private static final double MAX_LIFT = 5, LIFT_STEP = 0.5;
    /**
     * What each way of making room costs, against the others: a block of lift, a place less in the bottom row,
     * lining up behind the looper, and rows one behind the other rather than stacked up
     */
    private static final double LIFT_COST = 1, NARROWING_COST = 0.75, BEHIND_COST = 4.5, DEEP_COST = 2,
        PULL_IN_COST = 1;
    /** How far in front of the looper the middle of the band may be, as in a small room, furthest first, in blocks */
    private static final double[] FRONT_DISTANCES = {FRONT_DISTANCE, 2.25, 1.5};
    /**
     * How often the band looks again for the best way to line up, in ticks, if nothing else made it, and how often
     * at most while the looper moves, as on a vehicle. A band with no room for all its allays, which takes longest
     * to look, looks again less often, as a while ({@link #CRAMPED_ARRANGE_TICKS}), or as moving.
     */
    private static final int ARRANGE_TICKS = 20, MOVING_ARRANGE_TICKS = 5, CRAMPED_ARRANGE_TICKS = 100;
    /** How close to each other two allays' places may be, in blocks */
    private static final double MIN_GAP = 1;
    /**
     * A place in the line-up
     * @param across How far across from the middle it is, in places
     * @param row Which row it's in: from the bottom, or from the front in a band whose rows are one behind the other
     */
    private record Slot(double across, int row) {}

    /**
     * A way of lining the band up
     * @param base How many allays its bottom (or front) row has
     * @param lift How much higher than usual it hovers, in blocks
     * @param behind Whether it's at the looper's back rather than in front of it
     * @param deep Whether its rows are one behind the other, as a band with no room to stack up has them
     * @param front How far from the looper the middle of its bottom row is, in blocks: less in a small room
     */
    private record Arrangement(int base, double lift, boolean behind, boolean deep, double front) {
        double cost(final int count) {
            return lift * LIFT_COST + (Math.min(MAX_BASE, count) - base) * NARROWING_COST
                + (behind ? BEHIND_COST : 0) + (deep ? DEEP_COST : 0) + (FRONT_DISTANCE - front) * PULL_IN_COST;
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
    private long arrangedAt = Long.MIN_VALUE;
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
     * <p>Where blocks are in the way, the whole band makes room (see {@link #arrange}). Each place must also have room
     * for an allay and be on the looper's side of any wall (see {@link #hasRoom}). The band looks again for room
     * now and then, and as soon as its size or the way the looper faces changes.</p>
     */
    void layOut(final Level level, final List<Allay> line, final long now) {
        places.clear();
        final int count = line.size();
        if (count == 0)
            return;

        final BlockPos looperPos = playback.host().getSoundPos();
        final boolean moved = !looperPos.equals(arrangedPos);
        final int lookAgain = roomForAll ? (moved ? MOVING_ARRANGE_TICKS : ARRANGE_TICKS)
            : (moved ? ARRANGE_TICKS : CRAMPED_ARRANGE_TICKS);
        if ((arrangement == null) || (count != arrangedCount) || (playback.host().getBandFacing() != arrangedFacing)
                || (now - arrangedAt >= lookAgain)) {
            arrangedAt = now;
            arrangedCount = count;
            arrangedPos = looperPos.immutable();
            arrangedFacing = playback.host().getBandFacing();
            arrange(level, line.get(0), count);
        }

        for (int i = 0; i < count; i++) {
            final Vec3 standIn = standIns.get(i);
            // No room anywhere: it hovers where it is
            places.put(line.get(i), (standIn != null) ? standIn
                : standIns.containsKey(i) ? line.get(i).position() : position(slots.get(i), arrangement));
        }
    }

    /**
     * Picks the way the band lines up: the cheapest (see {@link Arrangement#cost}) that has room for every allay.
     * The band may be lifted, as onto a stage, its bottom row narrowed, as in a corridor, both at once, or it may line
     * up behind the looper, or with its rows one behind the other, as under a low ceiling. If no way has room for
     * all, it takes the one with room for the most, and those it has no room for take the free places nearest theirs
     * around the looper, or hover where they are if there are none.
     */
    private void arrange(final Level level, final Allay probe, final int count) {
        final List<Arrangement> ways = WAYS.computeIfAbsent(count, BandLineUp::ways);
        // Many ways share places, and places their height: each is checked once
        final Map<Vec3, Boolean> roomAt = new HashMap<>();
        final Map<Double, Boolean> openUpTo = new HashMap<>();
        Arrangement best = null;
        List<Slot> bestSlots = null;
        boolean[] bestRoom = null;
        int mostRoom = -1;
        for (final Arrangement way : ways) {
            final List<Slot> layout = layout(count, way.base(), way.deep());
            final boolean[] room = new boolean[count];
            int fits = 0;
            for (int i = 0; i < count; i++) {
                room[i] = roomAt.computeIfAbsent(position(layout.get(i), way),
                    (place) -> hasRoom(level, probe, place, openUpTo));
                if (room[i])
                    fits++;
                // It can't have room for more than the best so far any more
                else if (fits + (count - 1 - i) <= mostRoom)
                    break;
            }
            if (fits > mostRoom) {
                best = way;
                bestSlots = layout;
                bestRoom = room;
                mostRoom = fits;
            }
            if (fits == count)
                break;
        }
        arrangement = best;
        slots = bestSlots;
        standIns.clear();
        roomForAll = mostRoom == count;
        if (roomForAll)
            return;

        // Free places around the looper, for those there's no room for
        final List<Vec3> taken = new ArrayList<>();
        for (int i = 0; i < count; i++)
            if (bestRoom[i])
                taken.add(position(slots.get(i), best));
        final Vec3 looper = Vec3.atBottomCenterOf(playback.host().getSoundPos());
        final List<Vec3> spots = new ArrayList<>();
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (double y = HEIGHT - 1; y <= HEIGHT + MAX_LIFT; y += LIFT_STEP)
                    if ((x != 0) || (z != 0))
                        spots.add(looper.add(x, y, z));
        for (int i = 0; i < count; i++) {
            if (bestRoom[i])
                continue;
            final Vec3 wanted = position(slots.get(i), best);
            spots.sort(Comparator.comparingDouble((spot) -> spot.distanceToSqr(wanted)));
            // The nearest that's far enough from the others and has room, looking only as far as it must
            Vec3 nearest = null;
            for (final Vec3 spot : spots) {
                if (taken.stream().allMatch((other) -> other.distanceTo(spot) >= MIN_GAP)
                        && roomAt.computeIfAbsent(spot, (place) -> hasRoom(level, probe, place, openUpTo))) {
                    nearest = spot;
                    break;
                }
            }
            standIns.put(i, nearest);
            if (nearest != null)
                taken.add(nearest);
        }
    }

    /** The ways a band of each size may line up, cheapest first */
    private static final Map<Integer, List<Arrangement>> WAYS = new ConcurrentHashMap<>();
    private static List<Arrangement> ways(final int count) {
        final List<Arrangement> ways = new ArrayList<>();
        for (final boolean deep : new boolean[] {false, true})
            for (final boolean behind : new boolean[] {false, true})
                for (int base = Math.min(MAX_BASE, count); base >= 1; base--)
                    for (double lift = 0; lift <= MAX_LIFT; lift += LIFT_STEP)
                        for (final double front : FRONT_DISTANCES)
                            // A band one deep is the same stacked or not
                            if (!deep || (base < count))
                                ways.add(new Arrangement(base, lift, behind, deep, front));
        ways.sort(Comparator.comparingDouble((way) -> way.cost(count)));
        return List.copyOf(ways);
    }

    /**
     * @return Whether the place has room for an allay, and is on the looper's side of any wall or ceiling: nothing is
     * in the way of a line straight up from the looper to the place's height, nor of one across from there to it.
     * A place in a chunk that isn't loaded has none, so no chunk is loaded to look.
     * @param openUpTo Whether the line up from the looper is open to each height, as worked out so far
     */
    private boolean hasRoom(final Level level, final Allay probe, final Vec3 place, final Map<Double, Boolean> openUpTo) {
        if (!level.isLoaded(BlockPos.containing(place))
                || !level.noCollision(EntityType.ALLAY.getDimensions().makeBoundingBox(place)))
            return false;
        final Vec3 middle = place.add(0, 0.3, 0);
        final Vec3 looper = Vec3.atBottomCenterOf(playback.host().getSoundPos());
        final Vec3 above = new Vec3(looper.x, middle.y, looper.z), top = looper.add(0, 1.05, 0);
        if ((middle.y > top.y) && !openUpTo.computeIfAbsent(middle.y, (height) -> isOpen(level, probe, top, above)))
            return false;
        return isOpen(level, probe, above, middle);
    }
    /** @return Whether nothing is in the way of a line between the two points */
    private static boolean isOpen(final Level level, final Allay probe, final Vec3 from, final Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, probe))
            .getType() == HitResult.Type.MISS;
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
        return looper.add(forward.scale(way.behind() ? -ahead : ahead)).add(side.scale(slot.across() * SPACING))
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
