package com.stump.songcraft_instruments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stump.songcraft_instruments.client.verdarach.VerdarachPlaying;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * What the animations of players playing instruments share: their timing and easing, leaning the player's whole body,
 * restoring the pose stack and straightening heads back up after the player was rendered, and posing heads and shoulders
 * once vanilla posed the model.
 * <p>Each animation keeps its own render listeners, so that animations playing at once still stack in the same order.</p>
 * @see GenericInstrumentSway
 * @see DrummerMotion
 * @see MicrophoneSway
 * @see com.stump.songcraft_instruments.client.saxophone.SaxophonePlaying
 * @see com.stump.songcraft_instruments.client.gw2bass.Gw2BassPlaying
 * @see VerdarachPlaying
 */
@OnlyIn(Dist.CLIENT)
public final class PlayerAnimations {
    private PlayerAnimations() {}


    /**
     * @return The current time in seconds, which animations are timed by
     */
    public static double now() {
        return System.nanoTime() / 1e9;
    }

    /**
     * Eases a fade so that what it fades starts and settles softly
     */
    public static float ease(final double fade) {
        return (float) (fade * fade * (3 - 2 * fade));
    }


    /**
     * Leans the given player sideways about their feet, facing the way their body does
     * @param roll How far to lean them to the side, in degrees
     */
    public static void leanAboutFeet(final PoseStack poseStack, final Player player, final float partialTick,
                                     final float roll) {
        final float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyRot));
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyRot));
    }
    /**
     * Leans the given player forward or back and then sideways about their feet, facing the way their body does
     * @param pitch How far to lean them forward, in degrees; back when negative
     * @param roll How far to lean them to the side, in degrees
     */
    public static void leanAboutFeet(final PoseStack poseStack, final Player player, final float partialTick,
                                     final float pitch, final float roll) {
        final float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyRot));
    }


    /**
     * Moves the head and shoulders of players along with the instruments they're playing.
     * Called once vanilla posed the model for rendering.
     */
    public static void afterModelPosed(final HumanoidModel<?> model, final LivingEntity entity) {
        GenericInstrumentSway.moveHead(model, entity);
        DrummerMotion.moveHead(model, entity);
        MicrophoneSway.liftShoulders(model, entity);
        VerdarachPlaying.pose(model, entity);
    }


    /**
     * A pose an animation pushes onto the pose stack before a player is rendered, to be popped back off after
     */
    public static final class PoseLayer {
        /** Whether the pose was pushed for the player being rendered */
        private boolean pushed;

        /**
         * Pushes the pose, for the animation to move the player being rendered with
         */
        public void push(final PoseStack poseStack) {
            poseStack.pushPose();
            pushed = true;
        }

        /**
         * Pops the pose back off after the player was rendered, if it was pushed
         */
        public void pop(final PoseStack poseStack) {
            if (!pushed)
                return;

            poseStack.popPose();
            pushed = false;
        }
    }


    /**
     * The model whose head an animation rolled, for it to be straightened back up after.
     * Nothing else resets a head's roll, and the model is shared by all players.
     */
    public static final class HeadRoll {
        private HumanoidModel<?> rolledModel;

        /**
         * Notes that the given model's head was rolled
         */
        public void rolled(final HumanoidModel<?> model) {
            rolledModel = model;
        }

        /**
         * Straightens back up the head of whichever model was last rolled, so that no other player rendered with it
         * keeps the roll
         */
        public void straighten() {
            if (rolledModel == null)
                return;

            rolledModel.head.zRot = 0;
            rolledModel.hat.zRot = 0;
            rolledModel = null;
        }

        /**
         * Forgets the rolled model without straightening it, as the world it was rendered in is gone
         */
        public void forget() {
            rolledModel = null;
        }
    }
}
