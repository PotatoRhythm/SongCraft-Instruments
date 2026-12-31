package com.stump.songcraft_instruments.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.block.blockentity.drumset.DrumsetMotion;
import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.client.model.DrumsetAnimator;
import com.stump.songcraft_instruments.client.model.InstrumentModel;
import com.stump.songcraft_instruments.item.DrumsetBlockItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

/**
 * Renders the drumset item, with its parts moving to the notes played on it while a mob plays it in its hands,
 * as a placed drumset's do (see {@link DrumsetAnimator})
 */
public class DrumsetItemRenderer
        extends AbstractDyeableItemRenderer<DrumsetBlockItem> {
    private final DrumsetAnimator animator = new DrumsetAnimator();
    /** Whether the drumset being rendered is played by the mob holding it, so its parts move */
    private boolean animating;

    public DrumsetItemRenderer() {
        super(new InstrumentModel<>("drumset", "block"));
    }

    @Override
    protected int getDefaultDyeColor() {
        return DrumsetBlockEntity.DEFAULT_DYE_COLOR;
    }

    @Override
    public void preRender(PoseStack poseStack, DrumsetBlockItem animatable, BakedGeoModel model,
            MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick,
            packedLight, packedOverlay, red, green, blue, alpha);

        if (!isReRender) {
            final DrumsetMotion motion = HeldBlockInstruments.drumsOf(getCurrentItemStack());
            animating = motion != null;
            if (animating)
                animator.prepare(model, motion);
        }
    }

    // Moving a bone in both of these moves its cubes and its child bones alike

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        if (animating)
            animator.moveBone(poseStack, bone);
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    @Override
    public void renderChildBones(PoseStack poseStack, DrumsetBlockItem animatable, GeoBone bone,
            RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
            float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        if (animating)
            animator.moveBone(poseStack, bone);
        super.renderChildBones(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender,
            partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    @Override
    public void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        if (animating)
            animator.moveCube(poseStack, cube);
        super.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }
}
