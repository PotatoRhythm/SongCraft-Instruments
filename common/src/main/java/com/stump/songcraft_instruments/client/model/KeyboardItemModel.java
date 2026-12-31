package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.KeyboardBlockItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;

public class KeyboardItemModel extends InstrumentModel<KeyboardBlockItem> {

    public KeyboardItemModel() {
        super("keyboard", "block");
    }

    @Override
    public void setCustomAnimations(KeyboardBlockItem animatable, long instanceId, AnimationState<KeyboardBlockItem> animationState) {
        // The item shares the keyboard's bones, so keep its keys from showing a keyboard's pressed keys,
        // and only show those of a mob playing this keyboard in its hands
        KeyboardKeyAnimator.animateKeys(this, HeldBlockInstruments.keysOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
