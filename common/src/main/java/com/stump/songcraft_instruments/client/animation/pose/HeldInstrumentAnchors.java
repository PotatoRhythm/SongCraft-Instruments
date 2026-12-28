package com.stump.songcraft_instruments.client.animation.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.animation.playing.AnimalCallPlaying;
import com.stump.songcraft_instruments.client.animation.playing.BellChimesPlaying;
import com.stump.songcraft_instruments.client.animation.playing.ConcertinaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.DrumPlaying;
import com.stump.songcraft_instruments.client.animation.playing.FlutePlaying;
import com.stump.songcraft_instruments.client.animation.playing.Gw2BassPlaying;
import com.stump.songcraft_instruments.client.animation.playing.HeldStringPlaying;
import com.stump.songcraft_instruments.client.animation.playing.KalimbaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.OcarinaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.SteelDrumPlaying;
import com.stump.songcraft_instruments.client.animation.playing.SynthPlaying;
import com.stump.songcraft_instruments.client.animation.playing.VerdarachPlaying;
import com.stump.songcraft_instruments.client.animation.playing.XiaoPlaying;
import com.stump.songcraft_instruments.client.mob.AllayHeldInstruments;
import com.stump.songcraft_instruments.client.mob.BlockInstrumentHolding;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * <p>Every way a held instrument is placed differently from how its arm would carry it, in one place:
 * instruments that stay put while the arm holding them plays them, are held up to the mouth, or are stood in front
 * of the mob as blocks.</p>
 * Called by the held item layer around moving to the hand
 * ({@link com.stump.songcraft_instruments.mixins.optional.ItemInHandLayerMixin}), and the same way for the player
 * model standing in for an allay ({@link AllayHeldInstruments}). Each anchor only acts on the poses it knows,
 * so at most one of them moves a given instrument.
 */
public abstract class HeldInstrumentAnchors {

    /**
     * Called right before the held item layer moves to the hand
     */
    public static void beforeHand(final PoseStack poseStack) {
        VerdarachPlaying.beforeHand(poseStack);
        MouthHeldPose.beforeHand(poseStack);
    }

    /**
     * Called right after the held item layer moved to the given arm's hand, before it renders the item there
     * @param model The model of the entity holding the instrument
     */
    public static void anchor(final EntityModel<?> model, final LivingEntity entity, final ItemStack stack,
                              final HumanoidArm arm, final PoseStack poseStack) {
        Gw2BassPlaying.anchorHeldBass(model, entity, arm, poseStack);
        VerdarachPlaying.anchorHeldHorn(model, entity, arm, poseStack);
        HeldStringPlaying.anchorHeldInstrument(model, stack, arm, poseStack);
        SteelDrumPlaying.anchorHeldDrum(model, arm, poseStack);
        KalimbaPlaying.anchorHeld(model, arm, poseStack);
        DrumPlaying.anchorHeld(model, arm, poseStack);
        SynthPlaying.anchorHeld(model, arm, poseStack);
        ConcertinaPlaying.anchorHeld(model, arm, poseStack);
        BellChimesPlaying.anchorHeld(model, arm, poseStack);
        XiaoPlaying.anchorHeld(model, arm, poseStack);
        OcarinaPlaying.anchorHeld(model, arm, poseStack);
        FlutePlaying.anchorHeld(model, arm, poseStack);
        AnimalCallPlaying.anchorHeld(model, arm, poseStack);
        BlockInstrumentHolding.anchorHeld(model, entity, stack, arm, poseStack);
        AllayHeldInstruments.anchorHeld(model, entity, stack, arm, poseStack);
    }
}
