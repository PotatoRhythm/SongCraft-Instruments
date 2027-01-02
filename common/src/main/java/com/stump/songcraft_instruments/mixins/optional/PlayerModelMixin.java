package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.client.animation.PlayerAnimations;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps players playing an instrument in the pose they play it in with Animation Overhaul installed, which would
 * otherwise replace it with its own (see {@link PlayerAnimations#keepsPlayingPose}).
 * <p>Its animations are applied by playerAnimator, right before the outer layer of the skin is moved along with the body.
 * The pose is noted before that, and put back after: the priority is above playerAnimator's 2000 to come after it.</p>
 * <p>Should another mod change the method, this is skipped rather than failing.</p>
 */
@Mixin(value = PlayerModel.class, priority = 2500)
public abstract class PlayerModelMixin {

    /** How {@link #songcraft_instruments$parts the parts} are posed for playing, null when they aren't to be kept so */
    @Unique
    private PartPose[] songcraft_instruments$playingPose;

    @Inject(
        method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/HumanoidModel;setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            shift = At.Shift.AFTER
        ),
        require = 0
    )
    private void songcraft_instruments$notePlayingPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                                       float netHeadYaw, float headPitch, CallbackInfo ci) {
        songcraft_instruments$playingPose = null;
        if (!PlayerAnimations.keepsPlayingPose(entity))
            return;

        final ModelPart[] parts = songcraft_instruments$parts();
        songcraft_instruments$playingPose = new PartPose[parts.length];
        for (int i = 0; i < parts.length; i++)
            songcraft_instruments$playingPose[i] = parts[i].storePose();
    }

    @Inject(
        method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/geom/ModelPart;copyFrom(Lnet/minecraft/client/model/geom/ModelPart;)V",
            ordinal = 0
        ),
        require = 0
    )
    private void songcraft_instruments$restorePlayingPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                                          float netHeadYaw, float headPitch, CallbackInfo ci) {
        final PartPose[] pose = songcraft_instruments$playingPose;
        if (pose == null)
            return;
        songcraft_instruments$playingPose = null;

        final ModelPart[] parts = songcraft_instruments$parts();
        for (int i = 0; i < parts.length; i++) {
            // Not ModelPart#loadPose, which also resets the scale
            parts[i].setPos(pose[i].x, pose[i].y, pose[i].z);
            parts[i].setRotation(pose[i].xRot, pose[i].yRot, pose[i].zRot);
        }
    }

    @Unique
    private ModelPart[] songcraft_instruments$parts() {
        final HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        return new ModelPart[] {
            model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg
        };
    }
}
