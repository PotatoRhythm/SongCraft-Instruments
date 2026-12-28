package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.client.platform.ArmPoseTransformer;
import com.stump.songcraft_instruments.mixins.fabric.client.ArmPoseAccessor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.apache.commons.lang3.ArrayUtils;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Adds the mod's arm poses to the game's. To be done before any model is rendered,
 * as the game's code only looks up once how many poses there are.
 */
public final class ArmPoses {
    private static final Map<ArmPose, ArmPoseTransformer> TRANSFORMERS = new IdentityHashMap<>();

    private ArmPoses() {}

    public static ArmPose create(final String name, final boolean twoHanded, final ArmPoseTransformer transformer) {
        final ArmPose[] poses = ArmPoseAccessor.getPoses();
        final ArmPose pose = ArmPoseAccessor.create("SONGCRAFT_INSTRUMENTS_" + name.toUpperCase(Locale.ROOT), poses.length, twoHanded);
        ArmPoseAccessor.setPoses(ArrayUtils.add(poses, pose));

        TRANSFORMERS.put(pose, transformer);
        return pose;
    }

    /**
     * Poses the arms of the given model if the pose is one of the mod's
     */
    public static void apply(final ArmPose pose, final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm arm) {
        final ArmPoseTransformer transformer = TRANSFORMERS.get(pose);
        if (transformer != null)
            transformer.applyTransform(model, entity, arm);
    }
}
