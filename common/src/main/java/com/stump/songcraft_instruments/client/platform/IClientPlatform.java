package com.stump.songcraft_instruments.client.platform;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the mod needs from its mod loader on the client
 */
public interface IClientPlatform {
    ArmPose createArmPose(String name, boolean twoHanded, ArmPoseTransformer transformer);

    /**
     * Poses the arms of a model as the given arm pose of the mod does. Does nothing for any of the game's own
     * @param arm The arm that has the pose
     */
    void applyArmPose(ArmPose pose, HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm);

    /**
     * @return A new key mapping that is only in use while an instrument's screen is open,
     * so it doesn't get in the way of the game's own keys
     */
    KeyMapping createInstrumentKeyMapping(String name, InputConstants.Type type, int key, String category);

    /**
     * @return The key the given mapping is bound to
     */
    InputConstants.Key getKey(KeyMapping mapping);


    /**
     * Opens a screen over the current one, if there is one, which stays open and is drawn beneath it
     */
    void pushGuiLayer(Screen screen);
    /**
     * Closes the current screen, returning to the one it was opened over if there is one
     */
    void popGuiLayer();

    void setHeight(AbstractWidget widget, int height);


    /**
     * @return The given item model, first offered to be placed by {@code placement}
     */
    BakedModel withPlacement(BakedModel model, ItemPlacement placement);

    /**
     * @return A model that isn't of any block state or item, as registered in {@code LooperRenderer#MODELS}
     */
    BakedModel getExtraModel(ResourceLocation location);

    /**
     * Renders every quad of a block's model, untinted and with the light given
     */
    void renderModel(PoseStack.Pose pose, VertexConsumer consumer, BlockState state, BakedModel model, int light, int overlay);
}
