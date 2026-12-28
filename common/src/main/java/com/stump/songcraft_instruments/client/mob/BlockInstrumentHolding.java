package com.stump.songcraft_instruments.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.animation.pose.ModArmPose;
import com.stump.songcraft_instruments.client.animation.pose.MouthHeldPose;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.function.Supplier;

/**
 * <p>Has mobs playing an instrument that's played as a block hold it as if it stood placed in front of them:
 * the keyboard and koto lying level under their hands, the drumset on the ground before them, and the microphone
 * stand standing with its microphone at their mouth.</p>
 * The instrument is placed straight into the model's space, undoing where the held item layer and the item's own
 * display settings would put it, so those can stay as they are for carrying it.
 */
public abstract class BlockInstrumentHolding {

    /**
     * Where an instrument stands in front of the mob
     * @param bottom The middle of the model's bottom, in blocks, as its item renderer draws it
     * @param position Where that goes in the mob's model, in pixels from its neck (y down, -z ahead)
     * @param yaw How far the instrument is turned, in degrees
     * @param scale How big it is next to when placed
     * @param allayRaise How much higher it's held for an allay, in pixels in the model standing in for the allay's,
     *                   as the allay floats with its hands well above where a player's feet would be
     */
    private record Stand(Vector3f bottom, Vector3f position, float yaw, float scale, float allayRaise) {}

    private static final Map<Supplier<Item>, Stand> STANDS = Map.of(
        ModItems.KEYBOARD::get, new Stand(new Vector3f(-0.5f, 0, 0.026f), new Vector3f(0, 11.6f, -9), 0, 0.6f, 0),
        ModItems.KOTO::get, new Stand(new Vector3f(-0.503f, -0.5f, 0), new Vector3f(0, 12.7f, -9), 0, 0.6f, 0),
        ModItems.DRUMSET::get, new Stand(new Vector3f(0.1f, -0.548f, -0.084f), new Vector3f(0, 24, -13.5f), 0, 0.65f, 6),
        ModItems.MICROPHONE_STAND::get, new Stand(new Vector3f(0.006f, 0, -0.209f), new Vector3f(0, 24, -6), 0, 1.1f, 0)
    );

    private static @Nullable Stand standFor(final ItemStack stack) {
        for (final Map.Entry<Supplier<Item>, Stand> entry : STANDS.entrySet())
            if (stack.is(entry.getKey().get()))
                return entry.getValue();
        return null;
    }

    /**
     * Stands a block instrument a mob plays in front of it, rather than in its hand.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final LivingEntity entity, final ItemStack stack,
                                  final HumanoidArm arm, final PoseStack poseStack) {
        if (!(entity instanceof Mob) || !(parentModel instanceof HumanoidModel<?> model))
            return;
        if (((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) != ModArmPose.PLAYING_BLOCK_INSTRUMENT)
            return;
        final Stand stand = standFor(stack);
        if (stand == null)
            return;

        final boolean left = arm == HumanoidArm.LEFT;
        final BakedModel bakedModel = Minecraft.getInstance().getItemRenderer().getModel(stack, entity.level(), entity, entity.getId());
        final ItemTransform display = bakedModel.getTransforms().getTransform(
            left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);

        // What the held item layer and the display settings do after this, to be undone
        final PoseStack after = new PoseStack();
        after.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-90)));
        after.mulPose(new Quaternionf().rotationY((float) Math.toRadians(180)));
        after.translate((left ? -1 : 1) / 16f, 2 / 16f, -10 / 16f);
        display.apply(left, after);
        // The item renderer centers the item, and GeckoLib then moves its model back up a hair over the middle
        after.translate(0, 0.01f, 0);

        // Where the model should be: standing in front of the mob, the right way up in its upside down model space
        final PoseStack wanted = new PoseStack();
        final float raise = (entity instanceof Allay) ? stand.allayRaise : 0;
        wanted.translate(stand.position.x / 16, (stand.position.y - raise) / 16, stand.position.z / 16);
        wanted.mulPose(new Quaternionf().rotationX((float) Math.PI).rotateY((float) Math.toRadians(stand.yaw)));
        wanted.scale(stand.scale, stand.scale, stand.scale);
        wanted.translate(-stand.bottom.x, -stand.bottom.y, -stand.bottom.z);

        final Matrix4f placement = new Matrix4f(wanted.last().pose()).mul(after.last().pose().invert(new Matrix4f()));

        MouthHeldPose.backToBeforeHand(poseStack);
        final Vector3f translation = placement.getTranslation(new Vector3f());
        final Vector3f scale = placement.getScale(new Vector3f());
        poseStack.translate(translation.x, translation.y, translation.z);
        poseStack.mulPose(placement.getUnnormalizedRotation(new Quaternionf()).normalize());
        poseStack.scale(scale.x, scale.y, scale.z);
    }
}
