package com.stump.songcraft_instruments.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stump.songcraft_instruments.client.platform.ArmPoseTransformer;
import com.stump.songcraft_instruments.client.platform.IClientPlatform;
import com.stump.songcraft_instruments.client.platform.ItemPlacement;
import com.stump.songcraft_instruments.fabric.client.model.PlacedModel;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FabricClientPlatform implements IClientPlatform {

    @Override
    public ArmPose createArmPose(final String name, final boolean twoHanded, final ArmPoseTransformer transformer) {
        return ArmPoses.create(name, twoHanded, transformer);
    }
    @Override
    public void applyArmPose(final ArmPose pose, final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm arm) {
        ArmPoses.apply(pose, model, entity, arm);
    }

    @Override
    public KeyMapping createInstrumentKeyMapping(final String name, final InputConstants.Type type, final int key, final String category) {
        return new InstrumentKeyMapping(name, type, key, category);
    }
    @Override
    public InputConstants.Key getKey(final KeyMapping mapping) {
        return KeyBindingHelper.getBoundKeyOf(mapping);
    }

    @Override
    public void pushGuiLayer(final Screen screen) {
        // With no screen beneath it, the mouse is still the game's; only setScreen lets go of it
        if (Minecraft.getInstance().screen == null)
            Minecraft.getInstance().setScreen(screen);
        else
            GuiLayers.push(screen);
    }
    @Override
    public void popGuiLayer() {
        GuiLayers.pop();
    }
    @Override
    public void setHeight(final AbstractWidget widget, final int height) {
        widget.height = height;
    }


    @Override
    public BakedModel withPlacement(final BakedModel model, final ItemPlacement placement) {
        return new PlacedModel(model, placement);
    }

    @Override
    public BakedModel getExtraModel(final ResourceLocation location) {
        final ModelManager models = Minecraft.getInstance().getModelManager();
        final BakedModel model = ((FabricBakedModelManager) models).getModel(location);
        return (model == null) ? models.getMissingModel() : model;
    }
    @Override
    public void renderModel(final PoseStack.Pose pose, final VertexConsumer consumer, final BlockState state,
                            final BakedModel model, final int light, final int overlay) {
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
            pose, consumer, state, model, 1, 1, 1, light, overlay
        );
    }
}
