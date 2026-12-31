package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.KotoBlockItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;

public class KotoItemModel extends InstrumentModel<KotoBlockItem> {

    public KotoItemModel() {
        super("koto", "block");
    }

    @Override
    public void setCustomAnimations(KotoBlockItem animatable, long instanceId, AnimationState<KotoBlockItem> animationState) {
        // The item shares the koto's bones, so keep its strings from showing a placed koto's plucked strings,
        // and only show those of a mob playing this koto in its hands
        KotoStringAnimator.animateStrings(this, HeldBlockInstruments.stringsOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
