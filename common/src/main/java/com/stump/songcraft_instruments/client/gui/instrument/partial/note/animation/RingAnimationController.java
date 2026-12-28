package com.stump.songcraft_instruments.client.gui.instrument.partial.note.animation;

import com.stump.songcraft_instruments.client.animation.AnimationController;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.NoteRing;

public class RingAnimationController extends AnimationController {
    public static final float INIT_ALPHA = -.08f;

    protected final double initSize;
    protected final NoteRing ring;
    
    protected final double ringSizeMultiplier;

    public RingAnimationController(double duration, double ringSizeMultiplier, final NoteRing ring) {
        super(duration, 1.1);
        this.ringSizeMultiplier = ringSizeMultiplier;
        this.ring = ring;

        initSize = ring.noteButton.instrumentScreen.getNoteSize() * .8;
    }


    private double dSize;

    @Override
    protected void animFrame(final double targetTime, final double deltaValue) {
        ring.size = (int)(dSize += deltaValue * ringSizeMultiplier);

        if (getAnimTime() < targetTime / 1.75f)
            ring.alpha += (float)(deltaValue * 1.5f);
        else
            ring.alpha -= (float)(deltaValue);
    }


    @Override
    protected void resetAnimVars() {
        super.resetAnimVars();

        ring.size = (int)(dSize = initSize);
        ring.alpha = INIT_ALPHA;
    }

    public void play(final float initAlpha) {
        this.play();
        ring.alpha = initAlpha;
    }
    
}