package com.stump.songcraft_instruments.mixins.fabric.client;

import net.minecraft.client.model.HumanoidModel.ArmPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * For {@link com.stump.songcraft_instruments.fabric.client.ArmPoses} to add poses
 */
@Mixin(ArmPose.class)
public interface ArmPoseAccessor {
    @Invoker("<init>")
    static ArmPose create(final String name, final int ordinal, final boolean twoHanded) {
        throw new AssertionError();
    }

    @Accessor("$VALUES")
    static ArmPose[] getPoses() {
        throw new AssertionError();
    }
    @Mutable
    @Accessor("$VALUES")
    static void setPoses(final ArmPose[] poses) {
        throw new AssertionError();
    }
}
