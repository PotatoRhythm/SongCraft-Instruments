package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.block.blockentity.KotoBlockEntity;
import software.bernie.geckolib.core.animation.AnimationState;

public class KotoModel extends InstrumentModel<KotoBlockEntity> {

    public KotoModel() {
        super("koto", "block");
    }

    @Override
    public void setCustomAnimations(KotoBlockEntity animatable, long instanceId, AnimationState<KotoBlockEntity> animationState) {
        KotoStringAnimator.animateStrings(this, animatable.getKotoStrings());
    }
}
