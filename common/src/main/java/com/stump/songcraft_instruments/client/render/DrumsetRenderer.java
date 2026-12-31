package com.stump.songcraft_instruments.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.client.model.DrumsetAnimator;
import com.stump.songcraft_instruments.client.model.InstrumentModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

/**
 * Renders the drumset with its parts moving to the notes played on it, see {@link DrumsetAnimator}
 */
public class DrumsetRenderer extends AbstractDyeableBlockRenderer<DrumsetBlockEntity> {
    private final DrumsetAnimator animator = new DrumsetAnimator();

    public DrumsetRenderer(BlockEntityRendererProvider.Context context) {
        super(new InstrumentModel<>("drumset", "block"));
    }

    @Override
    public void preRender(PoseStack poseStack, DrumsetBlockEntity animatable, BakedGeoModel model,
            MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick,
            packedLight, packedOverlay, red, green, blue, alpha);

        if (!isReRender)
            animator.prepare(model, animatable);
    }

    // Moving a bone in both of these moves its cubes and its child bones alike

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        animator.moveBone(poseStack, bone);
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    @Override
    public void renderChildBones(PoseStack poseStack, DrumsetBlockEntity animatable, GeoBone bone,
            RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
            float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        animator.moveBone(poseStack, bone);
        super.renderChildBones(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender,
            partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    @Override
    public void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        animator.moveCube(poseStack, cube);
        super.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }
}
