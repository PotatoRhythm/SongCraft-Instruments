package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.block.blockentity.MicrophoneStandBlockEntity;
import software.bernie.geckolib.core.animation.AnimationState;

public class MicrophoneStandModel extends InstrumentModel<MicrophoneStandBlockEntity> {

    public MicrophoneStandModel() {
        super("microphone_stand", "block");
    }

    @Override
    public void setCustomAnimations(MicrophoneStandBlockEntity animatable, long instanceId, AnimationState<MicrophoneStandBlockEntity> animationState) {
        MicrophonePulseAnimator.animateMic(this, animatable.getMicPulse());
    }
}