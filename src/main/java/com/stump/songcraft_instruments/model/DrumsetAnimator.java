package com.stump.songcraft_instruments.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.block.blockentity.drumset.DrumsetMotion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * <p>Moves the parts of the drumset model along with its {@link DrumsetMotion}, as the drumset renders.</p>
 * Every part moves about where it really is in the model: drums swell from their middle, cymbals tilt on top of
 * their stand, toms bob on their arm and pedals hinge at the heel. Those points are measured from the model
 * itself, so they stay right if the model is changed, as long as its bones keep their names.
 * <p>
 * The pedals are single bones, so their moving parts are told apart by their shape:
 * the footboard is the tilted plate, the link up from its toe the thin upright rod,
 * and the bass pedal's beater the thin slanted rod with the cube on its end.
 * <p>
 * Everything is worked in the space of each part's bone, in blocks, as GeckoLib lays the model out:
 * the drummer sits towards +X.
 */
@OnlyIn(Dist.CLIENT)
public class DrumsetAnimator {
    // The model's bones

    /** The shells of the drums, in the order of {@link DrumsetMotion}'s drums */
    private static final String[] DRUM_BONES = {"drum part", "drum_part3", "drum_part4", "drum_part5", "drum_part2"};
    /** The mounted toms, with their shells and hardware, and the arm they hang from */
    private static final String[] TOM_MOUNT_BONES = {"tom 1", "tom 2"};
    private static final String TOM_ARM_BONE = "bone";
    /** The cymbals that wobble on their own, in the order of {@link DrumsetMotion}'s cymbals */
    private static final String[][] CYMBAL_BONES = {
        {"hihat_layer_6", "crash_layer_2", "crash_layer_3"},
        {"hihat layer 1", "crash layer 2", "crash layer 3"},
        {"ride layer 1", "ride layer2", "ride layer 3"},
        {"hihat_layer_4", "hihat_layer_2", "hihat_layer_3"}
    };
    private static final String HI_HAT_BOTTOM_BONE = "hihat bottom", HI_HAT_STAND_BONE = "hihat";
    private static final String BASS_PEDAL_BONE = "bass drum foot pedal", HI_HAT_PEDAL_BONE = "hihat foot pedal";

    // How far parts move, with lengths in blocks

    /**
     * How much each drum's shell swells across and squashes along its length on a full stroke,
     * and how far it dips down on its stand, in the order of the drums.
     * The bass drum lies on its side and swells about its bottom, so it doesn't sink into the floor;
     * it only swells up by half as much, to not push into the toms mounted on it.
     */
    private static final float[] DRUM_SWELL = {0.045f, 0.06f, 0.035f, 0.035f, 0.032f},
        DRUM_SQUASH = {0.03f, 0.06f, 0.03f, 0.03f, 0.03f},
        DRUM_DIP = {0, 0.3f / 16, 0, 0, 0.12f / 16};
    private static final float KICK_DRUM_RISE = 0.5f;
    /**
     * How far the mounted toms dip down on their arm on a full stroke, and how far they tilt along with it
     */
    private static final float TOM_DIP = 0.1f / 16, TOM_ROCK_ANGLE = rad(1f);
    /** How far each cymbal tilts on a full stroke, in the order of the cymbals */
    private static final float[] CYMBAL_ANGLE = {rad(8), rad(8), rad(4), rad(5), rad(3.5f)};
    /** How high the top hi-hat cymbal lifts when open */
    private static final float HI_HAT_OPEN_LIFT = 0.5f / 16;
    /** How far the bass pedal's footboard presses down, and the beater swings into the drum */
    private static final float BASS_PEDAL_ANGLE = rad(16), BEATER_ANGLE = rad(47);
    /** How far the hi-hat pedal's footboard presses down to shut the hi-hat, and rises as it's let up to open it */
    private static final float HI_HAT_PRESS_ANGLE = rad(12), HI_HAT_LET_UP_ANGLE = rad(6);
    /** How far behind the bass pedal's heel the drummer sits, for cymbals to be struck at the edge facing them */
    private static final float SEAT_DISTANCE = 9.5f / 16;

    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private @Nullable BakedGeoModel model;
    private Geometry geometry;
    private DrumsetMotion motion;


    /**
     * Readies the animator to render the given drumset with the given model, moving its motion along to now
     */
    public void prepare(final BakedGeoModel model, final DrumsetBlockEntity drumset) {
        prepare(model, drumset.getMotion());

        for (int cymbal = 0; cymbal < DrumsetMotion.CYMBAL_COUNT; cymbal++)
            if (geometry.cymbalModelCenters[cymbal] != null)
                drumset.setCymbalCenter(cymbal, geometry.cymbalModelCenters[cymbal]);
    }

    /**
     * Readies the animator to render a drumset with the given model and motion, moving the motion along to now
     */
    public void prepare(final BakedGeoModel model, final DrumsetMotion motion) {
        if (model != this.model) {
            this.model = model;
            geometry = new Geometry(model);
        }

        this.motion = motion;
        motion.update(System.nanoTime() / 1e9);
    }

    /**
     * Moves the given bone, with its cubes and child bones, to where its part is right now.
     * Called once the bone's own transforms are applied.
     */
    public void moveBone(final PoseStack poseStack, final GeoBone bone) {
        if (geometry == null)
            return;

        final Role role = geometry.boneRoles.get(bone);
        if (role == null)
            return;

        switch (role.part) {
            case DRUM -> pulseDrum(poseStack, role.index);
            case TOM_MOUNT -> rockTom(poseStack, role.index);
            case CYMBAL -> tiltCymbal(poseStack, role.index, geometry.cymbalCenters[role.index]);

            case HI_HAT_TOP -> {
                // Clamped together with the bottom cymbal, lifted off it, then wobbling on its own
                tiltCymbal(poseStack, DrumsetMotion.HI_HAT_PAIR, geometry.cymbalCenters[DrumsetMotion.HI_HAT_PAIR]);
                poseStack.translate(0, hiHatLift(), 0);
                tiltCymbal(poseStack, DrumsetMotion.HI_HAT_TOP, geometry.cymbalCenters[DrumsetMotion.HI_HAT_TOP]);
            }
            case HI_HAT_BOTTOM ->
                tiltCymbal(poseStack, DrumsetMotion.HI_HAT_PAIR, geometry.cymbalCenters[DrumsetMotion.HI_HAT_PAIR]);
        }
    }

    /**
     * Moves the given cube to where its part is right now, for the moving parts of bones that are otherwise still.
     * Called before the cube's own transforms are applied.
     */
    public void moveCube(final PoseStack poseStack, final GeoCube cube) {
        if (geometry == null)
            return;

        final CubeRole role = geometry.cubeRoles.get(cube);
        if (role == null)
            return;

        switch (role) {
            case BASS_FOOTBOARD -> pressFootboard(poseStack, geometry.bassPedal, bassPedalAngle());
            case BASS_LINK -> pullLink(poseStack, geometry.bassPedal, bassPedalAngle());
            case BEATER -> rotateAbout(poseStack, geometry.bassPedal.hub, geometry.bassPedal.hinge,
                BEATER_ANGLE * motion.beater());

            case HI_HAT_FOOTBOARD -> pressFootboard(poseStack, geometry.hiHatPedal, hiHatPedalAngle());
            case HI_HAT_LINK -> pullLink(poseStack, geometry.hiHatPedal, hiHatPedalAngle());
            case HI_HAT_PULL_ROD -> poseStack.translate(0, hiHatLift(), 0);
        }
    }


    private void pulseDrum(final PoseStack poseStack, final int drum) {
        final Vector3f pivot = geometry.drumPivots[drum];
        final float pulse = clamp(motion.drumPulse(drum), -1, 1.4f);
        final float swell = 1 + DRUM_SWELL[drum] * pulse, squash = 1 - DRUM_SQUASH[drum] * pulse;

        poseStack.translate(pivot.x, pivot.y - DRUM_DIP[drum] * pulse, pivot.z);
        if (drum == DrumsetMotion.KICK_DRUM)
            // Lies on its side, facing the drummer
            poseStack.scale(squash, 1 + DRUM_SWELL[drum] * KICK_DRUM_RISE * pulse, swell);
        else
            poseStack.scale(swell, squash, swell);
        poseStack.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    /**
     * Bobs a mounted tom on its arm.
     * Its shell swells together with its rims and lugs, so it doesn't push through them, and away from the arm.
     */
    private void rockTom(final PoseStack poseStack, final int tom) {
        final Vector3f pivot = geometry.tomPivots[tom], away = geometry.tomDirections[tom];
        if (pivot == null)
            return;

        final float rock = clamp(motion.tomRock(tom), -1.4f, 1.4f);
        poseStack.translate(0, -TOM_DIP * rock, 0);
        rotateAbout(poseStack, pivot, dipAxis(away), TOM_ROCK_ANGLE * rock);

        final int drum = DrumsetMotion.TOM_1 + tom;
        final Vector3f swellPivot = geometry.tomSwellPivots[tom];
        final float pulse = clamp(motion.drumPulse(drum), -1, 1.4f);
        final float swell = 1 + DRUM_SWELL[drum] * pulse, squash = 1 - DRUM_SQUASH[drum] * pulse;
        poseStack.translate(swellPivot.x, swellPivot.y, swellPivot.z);
        poseStack.scale(swell, squash, swell);
        poseStack.translate(-swellPivot.x, -swellPivot.y, -swellPivot.z);
    }


    private void tiltCymbal(final PoseStack poseStack, final int cymbal, final @Nullable CymbalCenter center) {
        if (center == null)
            return;

        final float tilt = motion.cymbalTilt(cymbal), swirl = motion.cymbalSwirl(cymbal);
        // Dips the edge facing the drummer, and swirls about the line towards them
        final Vector3f rotation = dipAxis(center.towardsDrummer).mul(tilt)
            .add(new Vector3f(center.towardsDrummer).mul(swirl))
            .mul(CYMBAL_ANGLE[cymbal]);

        final float angle = rotation.length();
        if (angle < 1e-5f)
            return;

        rotateAbout(poseStack, center.position, rotation.div(angle), angle);
    }

    /**
     * @return How high the top hi-hat cymbal is lifted from its rest, in blocks
     */
    private float hiHatLift() {
        final float lift = motion.hiHatLift();
        return (lift < 0) ? lift * geometry.hiHatGap : lift * HI_HAT_OPEN_LIFT;
    }

    private float bassPedalAngle() {
        return BASS_PEDAL_ANGLE * motion.beater();
    }

    private float hiHatPedalAngle() {
        final float press = motion.hiHatPedal();
        return press * ((press > 0) ? HI_HAT_PRESS_ANGLE : HI_HAT_LET_UP_ANGLE);
    }

    private static void pressFootboard(final PoseStack poseStack, final @Nullable Pedal pedal, final float angle) {
        if (pedal != null)
            rotateAbout(poseStack, pedal.heel, pedal.hinge, angle);
    }

    /**
     * Stretches the link up from the footboard's toe down along with the toe, as though it unwinds off the pedal's cam
     */
    private static void pullLink(final PoseStack poseStack, final @Nullable Pedal pedal, final float angle) {
        if (pedal == null)
            return;

        final Vector3f toe = new Vector3f(pedal.toe).sub(pedal.heel)
            .rotate(new Quaternionf().rotationAxis(angle, pedal.hinge))
            .add(pedal.heel);
        final float drop = pedal.toe.y - toe.y;

        final float length = pedal.linkTop - pedal.linkBottom;
        if (length <= 0)
            return;

        poseStack.translate(0, pedal.linkTop, 0);
        poseStack.scale(1, Math.max(0.1f, (length + drop) / length), 1);
        poseStack.translate(0, -pedal.linkTop, 0);
    }


    private static void rotateAbout(final PoseStack poseStack, final Vector3f pivot, final Vector3f axis, final float angle) {
        if (angle == 0)
            return;

        poseStack.translate(pivot.x, pivot.y, pivot.z);
        poseStack.mulPose(new Quaternionf().rotationAxis(angle, axis));
        poseStack.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    /**
     * @return The axis about which a positive turn dips down whatever lies the given level way out
     */
    private static Vector3f dipAxis(final Vector3f away) {
        return new Vector3f(UP).cross(away).normalize();
    }

    private static float clamp(final float value, final float min, final float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float rad(final float degrees) {
        return (float) Math.toRadians(degrees);
    }


    private enum Part { DRUM, TOM_MOUNT, CYMBAL, HI_HAT_TOP, HI_HAT_BOTTOM }
    private record Role(Part part, int index) {}

    private enum CubeRole { BASS_FOOTBOARD, BASS_LINK, BEATER, HI_HAT_FOOTBOARD, HI_HAT_LINK, HI_HAT_PULL_ROD }

    /**
     * @param position Where the cymbal pivots, at the middle of its disc
     * @param towardsDrummer The level way from the cymbal to the drummer, whose edge is struck
     */
    private record CymbalCenter(Vector3f position, Vector3f towardsDrummer) {}

    /**
     * Where a pedal hinges and links up
     * @param heel Where the footboard hinges at its heel
     * @param toe The tip of the footboard, which the link pulls down from
     * @param hinge The axis the footboard and beater turn about, so that a positive turn presses the pedal
     * @param hub Where the beater turns about
     * @param linkTop How high the link up from the toe reaches
     */
    private record Pedal(Vector3f heel, Vector3f toe, Vector3f hinge, Vector3f hub, float linkTop, float linkBottom) {}


    /**
     * Where the moving parts of a drumset model are, measured from the model once
     */
    private static final class Geometry {
        final Map<GeoBone, Role> boneRoles = new IdentityHashMap<>();
        final Map<GeoCube, CubeRole> cubeRoles = new IdentityHashMap<>();

        final Vector3f[] drumPivots = new Vector3f[DrumsetMotion.DRUM_COUNT];
        final Vector3f[] tomPivots = new Vector3f[TOM_MOUNT_BONES.length], tomDirections = new Vector3f[TOM_MOUNT_BONES.length];
        /** Where each mounted tom swells from: its bottom, on the side facing its arm */
        final Vector3f[] tomSwellPivots = new Vector3f[TOM_MOUNT_BONES.length];
        final CymbalCenter[] cymbalCenters = new CymbalCenter[DrumsetMotion.CYMBAL_COUNT];
        /** Where each cymbal is in the model, for players to look towards */
        final Vec3[] cymbalModelCenters = new Vec3[DrumsetMotion.CYMBAL_COUNT];
        /** The gap between the hi-hat cymbals at rest */
        float hiHatGap;
        @Nullable Pedal bassPedal, hiHatPedal;

        Geometry(final BakedGeoModel model) {
            measureDrums(model);
            measureToms(model);
            measurePedals(model);
            measureCymbals(model);
        }

        private void measureDrums(final BakedGeoModel model) {
            for (int drum = 0; drum < DRUM_BONES.length; drum++) {
                final int index = drum;
                model.getBone(DRUM_BONES[drum]).ifPresent((bone) -> {
                    final Bounds bounds = Bounds.of(bone);
                    if (bounds.isEmpty())
                        return;

                    final Vector3f pivot = bounds.center();
                    if (index == DrumsetMotion.KICK_DRUM)
                        pivot.y = bounds.min.y;

                    drumPivots[index] = pivot;
                    boneRoles.put(bone, new Role(Part.DRUM, index));
                });
            }
        }

        private void measureToms(final BakedGeoModel model) {
            final Optional<GeoBone> arm = model.getBone(TOM_ARM_BONE);

            for (int tom = 0; tom < TOM_MOUNT_BONES.length; tom++) {
                final Optional<GeoBone> mount = model.getBone(TOM_MOUNT_BONES[tom]);
                final Optional<GeoBone> shell = model.getBone(DRUM_BONES[DrumsetMotion.TOM_1 + tom]);
                if (mount.isEmpty() || shell.isEmpty())
                    continue;

                final Bounds shellBounds = Bounds.of(shell.get());
                if (shellBounds.isEmpty())
                    continue;
                final Vector3f shellCenter = shellBounds.center();

                // Hang from the top of the arm, or from the top of the shell without one
                Vector3f pivot;
                final Bounds armBounds = arm.map((bone) -> inSpaceOf(mount.get(), bone, Bounds.of(bone)))
                    .orElse(Bounds.EMPTY);
                if (!armBounds.isEmpty()) {
                    pivot = armBounds.center();
                    pivot.y = armBounds.max.y;
                } else {
                    pivot = new Vector3f(shellCenter.x, shellBounds.max.y, shellCenter.z);
                }

                final Vector3f away = level(new Vector3f(shellCenter).sub(pivot));
                if (away == null)
                    continue;

                // Clamped to the end of the arm on its side
                if (!armBounds.isEmpty())
                    pivot = new Vector3f(pivot).add(new Vector3f(away).mul(armBounds.extentAlong(away)));

                // The whole tom swells from its bottom on the side facing the arm, its rims and lugs with it
                final Bounds tomBounds = Bounds.of(mount.get());
                final Vector3f swellPivot = tomBounds.center().sub(new Vector3f(away).mul(tomBounds.extentAlong(away)));
                swellPivot.y = tomBounds.min.y;

                tomPivots[tom] = pivot;
                tomDirections[tom] = away;
                tomSwellPivots[tom] = swellPivot;
                boneRoles.put(mount.get(), new Role(Part.TOM_MOUNT, tom));
                // Swelled along with the rest of the tom
                boneRoles.remove(shell.get());
            }
        }

        private void measurePedals(final BakedGeoModel model) {
            model.getBone(BASS_PEDAL_BONE).ifPresent((bone) ->
                bassPedal = measurePedal(bone, CubeRole.BASS_FOOTBOARD, CubeRole.BASS_LINK, true));
            model.getBone(HI_HAT_PEDAL_BONE).ifPresent((bone) ->
                hiHatPedal = measurePedal(bone, CubeRole.HI_HAT_FOOTBOARD, CubeRole.HI_HAT_LINK, false));

            // The rod running up the hi-hat stand to the top cymbal, which rises and falls with it
            model.getBone(HI_HAT_STAND_BONE).ifPresent((bone) -> {
                for (final GeoCube cube : bone.getCubes()) {
                    final Vec3 size = cube.size();
                    if (size.y >= 10 && size.x < 0.5 && size.z < 0.5)
                        cubeRoles.put(cube, CubeRole.HI_HAT_PULL_ROD);
                }
            });
        }

        private @Nullable Pedal measurePedal(final GeoBone bone, final CubeRole footboardRole, final CubeRole linkRole,
                                             final boolean hasBeater) {
            GeoCube footboard = null, link = null, shaft = null;
            float footboardHeight = 0;
            final List<GeoCube> blocks = new ArrayList<>();

            for (final GeoCube cube : bone.getCubes()) {
                final double[] size = {cube.size().x, cube.size().y, cube.size().z};
                Arrays.sort(size);
                final Bounds bounds = Bounds.of(cube);
                final float height = bounds.max.y - bounds.min.y;
                final float width = Math.max(bounds.max.x - bounds.min.x, bounds.max.z - bounds.min.z);

                if (size[0] < 0.7 && size[1] > 1 && size[2] > 3) {
                    // A plate; the footboard is the one tilted up
                    if (height > footboardHeight) {
                        footboard = cube;
                        footboardHeight = height;
                    }
                } else if (size[1] <= 0.35) {
                    // A thin rod; the link stands upright, while the beater slants back from its hub
                    if (width < height / 3)
                        link = cube;
                    else
                        shaft = cube;
                } else if (size[2] - size[0] < 0.01) {
                    blocks.add(cube);
                }
            }

            if (footboard == null)
                return null;

            // The heel is the low end of the footboard, and the toe the high end
            final List<Vector3f> corners = points(footboard);
            corners.sort(Comparator.comparingDouble((point) -> point.y));
            final Vector3f heel = average(corners.subList(0, corners.size() / 2));
            final Vector3f toe = average(corners.subList(corners.size() / 2, corners.size()));

            final Vector3f towardsToe = level(new Vector3f(toe).sub(heel));
            if (towardsToe == null)
                return null;
            final Vector3f hinge = dipAxis(towardsToe);

            cubeRoles.put(footboard, footboardRole);

            float linkTop = 0, linkBottom = 0;
            if (link != null) {
                final Bounds bounds = Bounds.of(link);
                linkTop = bounds.max.y;
                linkBottom = bounds.min.y;
                cubeRoles.put(link, linkRole);
            }

            // The beater swings about its hub, the lower of the pedal's small cubes; its head is the higher one
            Vector3f hub = toe;
            if (hasBeater && shaft != null) {
                blocks.sort(Comparator.comparingDouble((cube) -> Bounds.of(cube).center().y));

                if (blocks.size() >= 2) {
                    hub = Bounds.of(blocks.get(0)).center();
                    cubeRoles.put(blocks.get(blocks.size() - 1), CubeRole.BEATER);
                } else {
                    final List<Vector3f> ends = points(shaft);
                    ends.sort(Comparator.comparingDouble((point) -> point.y));
                    hub = average(ends.subList(0, ends.size() / 2));
                    if (blocks.size() == 1)
                        cubeRoles.put(blocks.get(0), CubeRole.BEATER);
                }
                cubeRoles.put(shaft, CubeRole.BEATER);
            }

            return new Pedal(heel, toe, hinge, hub, linkTop, linkBottom);
        }

        private void measureCymbals(final BakedGeoModel model) {
            // The drummer sits behind the bass pedal
            Vec3 seat = null;
            final Optional<GeoBone> bassPedalBone = model.getBone(BASS_PEDAL_BONE);
            if (bassPedalBone.isPresent() && bassPedal != null) {
                final Vector3f fromToe = level(new Vector3f(bassPedal.heel).sub(bassPedal.toe));
                if (fromToe != null)
                    seat = toModel(bassPedalBone.get(), new Vector3f(bassPedal.heel).add(fromToe.mul(SEAT_DISTANCE)));
            }

            for (int cymbal = 0; cymbal < CYMBAL_BONES.length; cymbal++) {
                final List<GeoBone> bones = new ArrayList<>();
                for (final String name : CYMBAL_BONES[cymbal])
                    model.getBone(name).ifPresent(bones::add);

                final Part part = (cymbal == DrumsetMotion.HI_HAT_TOP) ? Part.HI_HAT_TOP : Part.CYMBAL;
                final CymbalCenter center = measureCymbal(bones, seat, cymbal, part);

                if ((center != null) && (cymbal == DrumsetMotion.HI_HAT_TOP))
                    measureHiHatBottom(model, bones, seat);
            }
        }

        private void measureHiHatBottom(final BakedGeoModel model, final List<GeoBone> topBones,
                                        final @Nullable Vec3 seat) {
            final Optional<GeoBone> bottom = model.getBone(HI_HAT_BOTTOM_BONE);
            if (bottom.isEmpty())
                return;

            // The pair tilts about the bottom cymbal; the top one's own wobble is about itself
            final CymbalCenter center = measureCymbal(new ArrayList<>(List.of(bottom.get())), seat,
                DrumsetMotion.HI_HAT_PAIR, Part.HI_HAT_BOTTOM);
            if (center == null)
                return;

            // How far the top cymbal can come down before it rests on the bottom one
            final Bounds bottomBounds = Bounds.of(bottom.get());
            float topLowest = Float.POSITIVE_INFINITY;
            for (final GeoBone bone : topBones)
                topLowest = Math.min(topLowest, Bounds.of(bone).min.y);
            hiHatGap = Math.max(0, topLowest - bottomBounds.max.y);
        }

        private @Nullable CymbalCenter measureCymbal(final List<GeoBone> bones, final @Nullable Vec3 seat,
                                                     final int cymbal, final Part part) {
            // Bones nested in another of the cymbal's move along with it already
            bones.removeIf((bone) -> {
                for (GeoBone parent = bone.getParent(); parent != null; parent = parent.getParent())
                    if (bones.contains(parent))
                        return true;
                return false;
            });
            if (bones.isEmpty())
                return null;

            Bounds bounds = Bounds.EMPTY;
            for (final GeoBone bone : bones)
                bounds = bounds.union(Bounds.of(bone));
            if (bounds.isEmpty())
                return null;

            final Vector3f position = bounds.center();
            Vector3f towardsDrummer = (seat == null) ? null
                : level(toBone(bones.get(0), seat).sub(position));
            if (towardsDrummer == null)
                towardsDrummer = new Vector3f(1, 0, 0);

            final CymbalCenter center = new CymbalCenter(position, towardsDrummer);
            cymbalCenters[cymbal] = center;
            cymbalModelCenters[cymbal] = toModel(bones.get(0), position);

            for (final GeoBone bone : bones)
                boneRoles.put(bone, new Role(part, cymbal));
            return center;
        }
    }


    /**
     * A box around the points of a part, in its bone's space
     */
    private record Bounds(Vector3f min, Vector3f max) {
        static final Bounds EMPTY = new Bounds(
            new Vector3f(Float.POSITIVE_INFINITY), new Vector3f(Float.NEGATIVE_INFINITY)
        );

        static Bounds of(final List<Vector3f> points) {
            final Vector3f min = new Vector3f(Float.POSITIVE_INFINITY), max = new Vector3f(Float.NEGATIVE_INFINITY);
            for (final Vector3f point : points) {
                min.min(point);
                max.max(point);
            }
            return new Bounds(min, max);
        }

        static Bounds of(final GeoCube cube) {
            return of(points(cube));
        }

        /**
         * @return The box around the given bone's cubes and those of its child bones,
         * which share its space when they aren't turned themselves
         */
        static Bounds of(final GeoBone bone) {
            Bounds bounds = EMPTY;
            for (final GeoCube cube : bone.getCubes())
                bounds = bounds.union(of(cube));
            for (final GeoBone child : bone.getChildBones())
                bounds = bounds.union(of(child));
            return bounds;
        }

        Bounds union(final Bounds other) {
            return new Bounds(new Vector3f(min).min(other.min), new Vector3f(max).max(other.max));
        }

        boolean isEmpty() {
            return min.x > max.x;
        }

        Vector3f center() {
            return new Vector3f(min).add(max).mul(0.5f);
        }

        /**
         * @return How far the box reaches from its middle along the given level direction
         */
        float extentAlong(final Vector3f direction) {
            return (Math.abs(direction.x) * (max.x - min.x) + Math.abs(direction.z) * (max.z - min.z)) / 2;
        }

        List<Vector3f> corners() {
            final List<Vector3f> corners = new ArrayList<>(8);
            for (int i = 0; i < 8; i++)
                corners.add(new Vector3f(
                    ((i & 1) == 0) ? min.x : max.x, ((i & 2) == 0) ? min.y : max.y, ((i & 4) == 0) ? min.z : max.z
                ));
            return corners;
        }
    }

    /**
     * @return The given box in one bone's space, as a box in another bone's space
     */
    private static Bounds inSpaceOf(final GeoBone space, final GeoBone from, final Bounds bounds) {
        final List<Vector3f> points = new ArrayList<>(8);
        for (final Vector3f corner : bounds.corners())
            points.add(toBone(space, toModel(from, corner)));
        return Bounds.of(points);
    }

    /**
     * @return The corners of the given cube in its bone's space, turned the way GeckoLib turns it about its pivot
     */
    private static List<Vector3f> points(final GeoCube cube) {
        final Vector3f pivot = new Vector3f((float) cube.pivot().x, (float) cube.pivot().y, (float) cube.pivot().z).div(16);
        final Quaternionf rotation = new Quaternionf().rotationZYX(
            (float) cube.rotation().z, (float) cube.rotation().y, (float) cube.rotation().x
        );

        final List<Vector3f> points = new ArrayList<>();
        for (final GeoQuad quad : cube.quads()) {
            if (quad == null)
                continue;
            for (final GeoVertex vertex : quad.vertices())
                points.add(new Vector3f(vertex.position()).sub(pivot).rotate(rotation).add(pivot));
        }
        return points;
    }

    private static Vector3f average(final List<Vector3f> points) {
        final Vector3f sum = new Vector3f();
        for (final Vector3f point : points)
            sum.add(point);
        return sum.div(Math.max(1, points.size()));
    }

    /**
     * @return The level part of the given direction, made a unit long; null if it points straight up or down
     */
    private static @Nullable Vector3f level(final Vector3f direction) {
        final Vector3f level = new Vector3f(direction.x, 0, direction.z);
        return (level.lengthSquared() < 1e-8f) ? null : level.normalize();
    }


    /**
     * @return The given point in the given bone's space, in the model's space
     */
    private static Vec3 toModel(final GeoBone bone, final Vector3f point) {
        final Vector3f result = new Vector3f(point);
        for (GeoBone current = bone; current != null; current = current.getParent()) {
            final Vector3f pivot = pivotOf(current);
            result.sub(pivot)
                .mul(current.getScaleX(), current.getScaleY(), current.getScaleZ())
                .rotate(rotationOf(current))
                .add(pivot)
                .add(-current.getPosX() / 16, current.getPosY() / 16, current.getPosZ() / 16);
        }
        return new Vec3(result.x, result.y, result.z);
    }

    /**
     * @return The given point in the model's space, in the given bone's space
     */
    private static Vector3f toBone(final GeoBone bone, final Vec3 point) {
        final List<GeoBone> chain = new ArrayList<>();
        for (GeoBone current = bone; current != null; current = current.getParent())
            chain.add(0, current);

        final Vector3f result = new Vector3f((float) point.x, (float) point.y, (float) point.z);
        for (final GeoBone current : chain) {
            final Vector3f pivot = pivotOf(current);
            result.sub(-current.getPosX() / 16, current.getPosY() / 16, current.getPosZ() / 16)
                .sub(pivot)
                .rotate(rotationOf(current).conjugate())
                .div(nonZero(current.getScaleX()), nonZero(current.getScaleY()), nonZero(current.getScaleZ()))
                .add(pivot);
        }
        return result;
    }

    private static Vector3f pivotOf(final GeoBone bone) {
        return new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ()).div(16);
    }

    private static Quaternionf rotationOf(final GeoBone bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    private static float nonZero(final float scale) {
        return (scale == 0) ? 1 : scale;
    }
}
