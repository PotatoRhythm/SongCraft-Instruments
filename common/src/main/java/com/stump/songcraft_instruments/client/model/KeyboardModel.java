package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.block.blockentity.KeyboardBlockEntity;
import software.bernie.geckolib.core.animation.AnimationState;

public class KeyboardModel extends InstrumentModel<KeyboardBlockEntity> {

    public KeyboardModel() {
        super("keyboard", "block");
    }

    @Override
    public void setCustomAnimations(KeyboardBlockEntity animatable, long instanceId, AnimationState<KeyboardBlockEntity> animationState) {
        KeyboardKeyAnimator.animateKeys(this, animatable.getKeyboardKeys());
    }
}
