package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.block.blockentity.KeyboardStandBlockEntity;
import software.bernie.geckolib.core.animation.AnimationState;

public class KeyboardStandModel extends InstrumentModel<KeyboardStandBlockEntity> {

    public KeyboardStandModel() {
        super("keyboard", "block");
    }

    @Override
    public void setCustomAnimations(KeyboardStandBlockEntity animatable, long instanceId, AnimationState<KeyboardStandBlockEntity> animationState) {
        KeyboardKeyAnimator.animateKeys(this, animatable.getKeyboardKeys());
    }
}
