package com.stump.songcraft_instruments.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.platform.ArmPoseTransformer;
import com.stump.songcraft_instruments.client.platform.IClientPlatform;
import com.stump.songcraft_instruments.client.platform.ItemPlacement;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.settings.IKeyConflictContext;

public final class ForgeClientPlatform implements IClientPlatform {
    private static final IKeyConflictContext INSTRUMENT_KEY_CONFLICT_CONTEXT = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen instanceof InstrumentScreen;
        }
        @Override
        public boolean conflicts(final IKeyConflictContext other) {
            return this == other;
        }
    };

    @Override
    public ArmPose createArmPose(final String name, final boolean twoHanded, final ArmPoseTransformer transformer) {
        return ArmPose.create(name, twoHanded, transformer::applyTransform);
    }
    @Override
    public void applyArmPose(final ArmPose pose, final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm arm) {
        applyTransform(pose, model, entity, arm);
    }
    @SuppressWarnings("unchecked")
    private static <T extends LivingEntity> void applyTransform(final ArmPose pose, final HumanoidModel<T> model,
                                                                final LivingEntity entity, final HumanoidArm arm) {
        pose.applyTransform(model, (T) entity, arm);
    }

    @Override
    public KeyMapping createInstrumentKeyMapping(final String name, final InputConstants.Type type, final int key, final String category) {
        return new KeyMapping(name, INSTRUMENT_KEY_CONFLICT_CONTEXT, type, key, category);
    }
    @Override
    public InputConstants.Key getKey(final KeyMapping mapping) {
        return mapping.getKey();
    }

    @Override
    public void pushGuiLayer(final Screen screen) {
        // With no screen beneath it, the mouse is still the game's; only setScreen lets go of it
        if (Minecraft.getInstance().screen == null)
            Minecraft.getInstance().setScreen(screen);
        else
            Minecraft.getInstance().pushGuiLayer(screen);
    }
    @Override
    public void popGuiLayer() {
        Minecraft.getInstance().popGuiLayer();
    }
    @Override
    public void setHeight(final AbstractWidget widget, final int height) {
        widget.setHeight(height);
    }


    @Override
    public BakedModel withPlacement(final BakedModel model, final ItemPlacement placement) {
        return new PlacedModel(model, placement);
    }
    private static final class PlacedModel extends BakedModelWrapper<BakedModel> {
        private final ItemPlacement placement;

        private PlacedModel(final BakedModel original, final ItemPlacement placement) {
            super(original);
            this.placement = placement;
        }

        @Override
        public BakedModel applyTransform(final ItemDisplayContext context, final PoseStack poseStack,
                                         final boolean applyLeftHandTransform) {
            return placement.place(context, poseStack) ? this
                : super.applyTransform(context, poseStack, applyLeftHandTransform);
        }
    }

    @Override
    public BakedModel getExtraModel(final ResourceLocation location) {
        return Minecraft.getInstance().getModelManager().getModel(location);
    }
    @Override
    public void renderModel(final PoseStack.Pose pose, final VertexConsumer consumer, final BlockState state,
                            final BakedModel model, final int light, final int overlay) {
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
            pose, consumer, state, model, 1, 1, 1, light, overlay, ModelData.EMPTY, null
        );
    }
}
