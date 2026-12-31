package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.client.animation.parts.TromboneSlides;
import com.stump.songcraft_instruments.item.TromboneItem;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;

public class TromboneItemModel extends InstrumentModel<TromboneItem> {
    private static final String SLIDE_BONE = "Slide";
    /** How far out the slide goes in 7th position, in pixels */
    private static final float MAX_SLIDE_TRAVEL = 7;

    public TromboneItemModel() {
        super("trombone", "item");
    }

    @Override
    public void setCustomAnimations(TromboneItem animatable, long instanceId, AnimationState<TromboneItem> animationState) {
        final CoreGeoBone slide = getAnimationProcessor().getBone(SLIDE_BONE);
        if (slide == null)
            return;

        final ItemDisplayContext context = animationState.getData(DataTickets.ITEM_RENDER_PERSPECTIVE);
        final double extension = (context == null) ? 0 : TromboneSlides.extension(context);

        // The slide extends forward, away from the mouthpiece, which is towards negative Z
        slide.setPosZ(slide.getInitialSnapshot().getOffsetZ() - (float) extension * MAX_SLIDE_TRAVEL);
        slide.markPositionAsChanged();
    }
}
