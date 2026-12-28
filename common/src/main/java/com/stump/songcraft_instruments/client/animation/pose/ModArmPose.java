package com.stump.songcraft_instruments.client.animation.pose;

import com.stump.songcraft_instruments.client.animation.MicrophoneSway;
import com.stump.songcraft_instruments.client.animation.playing.AnimalCallPlaying;
import com.stump.songcraft_instruments.client.animation.playing.BellChimesPlaying;
import com.stump.songcraft_instruments.client.animation.playing.ConcertinaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.DrumPlaying;
import com.stump.songcraft_instruments.client.animation.playing.FlutePlaying;
import com.stump.songcraft_instruments.client.animation.playing.Gw2BassPlaying;
import com.stump.songcraft_instruments.client.animation.playing.HeldStringPlaying;
import com.stump.songcraft_instruments.client.animation.playing.KalimbaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.OcarinaPlaying;
import com.stump.songcraft_instruments.client.animation.playing.SaxophonePlaying;
import com.stump.songcraft_instruments.client.animation.playing.SteelDrumPlaying;
import com.stump.songcraft_instruments.client.animation.playing.SynthPlaying;
import com.stump.songcraft_instruments.client.animation.playing.XiaoPlaying;
import com.stump.songcraft_instruments.client.platform.ClientServices;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;

public abstract class ModArmPose {
    public static final float HAND_HEIGHT_ROT = .9f;

    public static void load() {}


    /** The holding arm a little out to its side, and the other reaching across the body to the instrument */
    public static final ArmPose PLAYING_ITEM_INSTRUMENT = ClientServices.CLIENT.createArmPose("playing_item_instrument", true,
        (model, entity, arm) -> {
            final boolean right = arm == HumanoidArm.RIGHT;
            model.rightArm.xRot = -HAND_HEIGHT_ROT;
            model.rightArm.zRot = right ? -0.35f : -0.85f;

            model.leftArm.xRot = -HAND_HEIGHT_ROT;
            model.leftArm.zRot = right ? 0.85f : 0.35f;
        }
    );

    /**
     * The electric guitar, bass guitar, cello or double bass being played, with one hand on the neck and the other
     * strumming or bowing the strings
     */
    public static final ArmPose PLAYING_HELD_STRINGS = ClientServices.CLIENT.createArmPose("playing_held_strings", true,
        HeldStringPlaying::poseArms
    );

    /** An ocarina held up to the mouth, with a hand at each end of it */
    public static final ArmPose PLAYING_OCARINA = ClientServices.CLIENT.createArmPose("playing_ocarina", true,
        OcarinaPlaying::poseArms
    );

    /** A xiao held down and forward from the lips, with a hand on it below the other */
    public static final ArmPose PLAYING_XIAO = ClientServices.CLIENT.createArmPose("playing_xiao", true,
        XiaoPlaying::poseArms
    );

    /** A steel drum held level in front of the body, with a hand on each side of it */
    public static final ArmPose PLAYING_STEEL_DRUM = ClientServices.CLIENT.createArmPose("playing_steel_drum", true,
        SteelDrumPlaying::poseArms
    );

    /** A kalimba held in front of the chest, with a hand on each side of it */
    public static final ArmPose PLAYING_KALIMBA = ClientServices.CLIENT.createArmPose("playing_kalimba", true,
        KalimbaPlaying::poseArms
    );

    /** A hand drum held upright in front of the waist, with both hands on its head */
    public static final ArmPose PLAYING_DRUM = ClientServices.CLIENT.createArmPose("playing_drum", true,
        DrumPlaying::poseArms
    );

    /** A synth held level in front of the waist, with both hands on its keys */
    public static final ArmPose PLAYING_SYNTH = ClientServices.CLIENT.createArmPose("playing_synth", true,
        SynthPlaying::poseArms
    );

    /** A flute held out sideways from the lips, with both hands under it */
    public static final ArmPose PLAYING_FLUTE = ClientServices.CLIENT.createArmPose("playing_flute", true,
        FlutePlaying::poseArms
    );

    /** A concertina held out in front of the chest, with a hand on each of its ends */
    public static final ArmPose PLAYING_CONCERTINA = ClientServices.CLIENT.createArmPose("playing_concertina", true,
        ConcertinaPlaying::poseArms
    );

    /** A rack of chime bells held up in front of the body by its edges, with a hand against each of its posts */
    public static final ArmPose PLAYING_BELL_CHIMES = ClientServices.CLIENT.createArmPose("playing_bell_chimes", true,
        BellChimesPlaying::poseArms
    );

    /** An animal call, a curved horn, held up to the lips in both hands */
    public static final ArmPose PLAYING_ANIMAL_CALL = ClientServices.CLIENT.createArmPose("playing_animal_call", true,
        AnimalCallPlaying::poseArms
    );

    public static final ArmPose PLAYING_BLOCK_INSTRUMENT = ClientServices.CLIENT.createArmPose("playing_block_instrument", true,
        (model, entity, arm) -> {
            model.rightArm.xRot = -HAND_HEIGHT_ROT;

            model.leftArm.xRot = -HAND_HEIGHT_ROT;
        }
    );


    /**Applies the default*/
    private static void defRightWind(ModelPart arm) {
        arm.xRot = -1.5f;
        arm.zRot = -0.35f;
        arm.yRot = -0.5f;
    }
    private static void defLeftWind(ModelPart arm) {
        arm.xRot = -1.5f;
        arm.zRot = 0.55f;
        arm.yRot = 0.5f;
    }

    public static final ArmPose PLAYING_WIND_INSTRUMENT = ClientServices.CLIENT.createArmPose("playing_wind_instrument", true,
        (model, entity, arm) -> {
            defRightWind(model.rightArm);
            defLeftWind(model.leftArm);
        }
    );
    /** The wind instrument pose, moving along with the notes played */
    public static final ArmPose PLAYING_SAXOPHONE = ClientServices.CLIENT.createArmPose("playing_saxophone", true,
        (model, entity, arm) -> {
            defRightWind(model.rightArm);
            defLeftWind(model.leftArm);
            SaxophonePlaying.moveArms(model, entity);
        }
    );
    public static final ArmPose PLAYING_NIGHTWIND_HORN_INSTRUMENT = ClientServices.CLIENT.createArmPose("playing_nightwind_horn_instrument", true,
        (model, entity, arm) -> {
            if (arm == HumanoidArm.RIGHT) {
                defRightWind(model.rightArm);

                model.leftArm.xRot = -1.65f;
                model.leftArm.zRot = -0.1f;
                model.leftArm.yRot = -0.1f;
            } else {
                defLeftWind(model.leftArm);

                model.rightArm.xRot = -1.65f;
                model.rightArm.zRot = 0.1f;
                model.rightArm.yRot = 0;
            }
        }
    );

    /** Both hands on the GW2 bass, playing along with the notes */
    public static final ArmPose PLAYING_GW2_BASS = ClientServices.CLIENT.createArmPose("playing_gw2_bass", true,
        Gw2BassPlaying::poseArms
    );

    /**
     * The GW2 Verdarach held up to the mouth, played as in Guild Wars 2.
     * The arms are posed by {@link com.stump.songcraft_instruments.client.animation.playing.VerdarachPlaying#pose}
     * once the model is posed, crouching included; this only sets them up for when that's skipped.
     */
    public static final ArmPose PLAYING_GW2_VERDARACH = ClientServices.CLIENT.createArmPose("playing_gw2_verdarach", true,
        (model, entity, arm) -> {
            defRightWind(model.rightArm);
            defLeftWind(model.leftArm);
        }
    );

    /** The free arm of a player singing with Sky's Aurora voice, raised out to the side */
    public static final ArmPose AURORA_RAISED = ClientServices.CLIENT.createArmPose("aurora_raised", false,
        (model, entity, arm) -> MicrophoneSway.raiseArm(model, arm)
    );

    /** Both arms of a player singing as the Meatball Man, flailing about over their head */
    public static final ArmPose MEATBALL_MAN_FLAIL = ClientServices.CLIENT.createArmPose("meatball_man_flail", false,
        MicrophoneSway::flailArm
    );

    public static final ArmPose PLAYING_MICROPHONE = ClientServices.CLIENT.createArmPose("playing_microphone", false,
            (model, entity, arm) -> {
                if (arm == HumanoidArm.RIGHT) {
                    model.rightArm.xRot = -1.35f;
                    model.rightArm.zRot = -0.35f;
                    model.rightArm.yRot = -0.5f;
                } else {
                    model.leftArm.xRot = -1.35f;
                    model.leftArm.zRot = 0.35f;
                    model.leftArm.yRot = 0.5f;
                }
            }
    );
}
