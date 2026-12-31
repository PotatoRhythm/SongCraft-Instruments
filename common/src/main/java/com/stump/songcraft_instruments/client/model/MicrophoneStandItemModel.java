package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.MicrophoneStandBlockItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;

public class MicrophoneStandItemModel extends InstrumentModel<MicrophoneStandBlockItem> {

    public MicrophoneStandItemModel() {
        super("microphone_stand", "block");
    }

    @Override
    public void setCustomAnimations(MicrophoneStandBlockItem animatable, long instanceId, AnimationState<MicrophoneStandBlockItem> animationState) {
        // The item shares the stand's bones, so keep its mic from following a placed stand's pulse,
        // and only follow that of a mob singing into this stand in its hands
        MicrophonePulseAnimator.animateMic(this, HeldBlockInstruments.pulseOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
