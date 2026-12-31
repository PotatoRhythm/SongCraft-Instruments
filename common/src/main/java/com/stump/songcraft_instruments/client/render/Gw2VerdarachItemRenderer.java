package com.stump.songcraft_instruments.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stump.songcraft_instruments.client.model.InstrumentModel;
import com.stump.songcraft_instruments.item.Gw2VerdarachItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class Gw2VerdarachItemRenderer extends GeoItemRenderer<Gw2VerdarachItem> {

    public Gw2VerdarachItemRenderer() {
        super(new InstrumentModel<>("gw2_verdarach", "item"));
    }

    @Override
    public void preRender(PoseStack poseStack, Gw2VerdarachItem animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                          int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick,
            packedLight, packedOverlay, red, green, blue, alpha);

        // Held in the right hand in third person, the horn is the left hand's mirror image.
        // Mirrored here rather than with a negative scale in the item's display settings: Minecraft works the
        // normals out wrong for those, lighting the model wrongly.
        if (!isReRender && renderPerspective == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            final PoseStack.Pose pose = poseStack.last();
            pose.pose().scale(-1, 1, 1);
            pose.normal().scale(-1, 1, 1);
        }
    }
}
