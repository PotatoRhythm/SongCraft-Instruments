package com.stump.songcraft_instruments.client.item;

import com.stump.songcraft_instruments.client.animation.pose.ModArmPose;
import com.stump.songcraft_instruments.client.render.DrumsetItemRenderer;
import com.stump.songcraft_instruments.client.render.Gw2BassItemRenderer;
import com.stump.songcraft_instruments.client.render.Gw2VerdarachItemRenderer;
import com.stump.songcraft_instruments.client.render.KeyboardItemRenderer;
import com.stump.songcraft_instruments.client.render.KotoItemRenderer;
import com.stump.songcraft_instruments.client.render.MicrophoneStandItemRenderer;
import com.stump.songcraft_instruments.client.render.TromboneItemRenderer;
import com.stump.songcraft_instruments.item.*;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * How the client shows each kind of {@link ExtendedItem}: the pose it's played in and what renders it
 */
public final class ItemClientExts {
    private static final Map<Class<? extends ExtendedItem>, Supplier<ItemClientExt>> EXTS = new HashMap<>();

    static {
        // For every instrument that isn't listed, by itself or as one of the kinds below
        posed(InstrumentItem.class, () -> ModArmPose.PLAYING_ITEM_INSTRUMENT);

        posed(AnimalCallItem.class, () -> ModArmPose.PLAYING_ANIMAL_CALL);
        posed(BellChimesItem.class, () -> ModArmPose.PLAYING_BELL_CHIMES);
        posed(ConcertinaItem.class, () -> ModArmPose.PLAYING_CONCERTINA);
        posed(DrumItem.class, () -> ModArmPose.PLAYING_DRUM);
        posed(FluteItem.class, () -> ModArmPose.PLAYING_FLUTE);
        posed(HeldStringInstrumentItem.class, () -> ModArmPose.PLAYING_HELD_STRINGS);
        posed(KalimbaItem.class, () -> ModArmPose.PLAYING_KALIMBA);
        posed(MicrophoneInstrumentItem.class, () -> ModArmPose.PLAYING_MICROPHONE);
        posed(OcarinaItem.class, () -> ModArmPose.PLAYING_OCARINA);
        posed(SteelDrumItem.class, () -> ModArmPose.PLAYING_STEEL_DRUM);
        posed(SynthItem.class, () -> ModArmPose.PLAYING_SYNTH);
        posed(XiaoItem.class, () -> ModArmPose.PLAYING_XIAO);

        posed(WindInstrumentItem.class, () -> ModArmPose.PLAYING_WIND_INSTRUMENT);
        posed(NightwindHornItem.class, () -> ModArmPose.PLAYING_NIGHTWIND_HORN_INSTRUMENT);
        posed(SaxophoneItem.class, () -> ModArmPose.PLAYING_SAXOPHONE);

        add(Gw2BassItem.class, () -> ModArmPose.PLAYING_GW2_BASS, Gw2BassItemRenderer::new);
        add(Gw2VerdarachItem.class, () -> ModArmPose.PLAYING_GW2_VERDARACH, Gw2VerdarachItemRenderer::new);
        add(TromboneItem.class, () -> ModArmPose.PLAYING_WIND_INSTRUMENT, TromboneItemRenderer::new);

        // Placed to be played
        rendered(DrumsetBlockItem.class, DrumsetItemRenderer::new);
        rendered(KeyboardBlockItem.class, KeyboardItemRenderer::new);
        rendered(KotoBlockItem.class, KotoItemRenderer::new);
        rendered(MicrophoneStandBlockItem.class, MicrophoneStandItemRenderer::new);
    }

    private ItemClientExts() {}

    // The poses and renderers are only gotten as they're used: Forge asks for these while the items are still being made

    private static void posed(final Class<? extends ExtendedItem> item, final Supplier<ArmPose> pose) {
        add(item, pose, () -> null);
    }
    private static void rendered(final Class<? extends ExtendedItem> item, final Supplier<BlockEntityWithoutLevelRenderer> renderer) {
        add(item, () -> null, renderer);
    }
    private static void add(final Class<? extends ExtendedItem> item, final Supplier<ArmPose> pose,
                            final Supplier<BlockEntityWithoutLevelRenderer> renderer) {
        EXTS.put(item, () -> new InstrumentItemClientExt(pose, renderer));
    }


    /**
     * @return How the client shows the given item: as its class is listed above, or else as the class it extends is
     */
    public static ItemClientExt create(final ExtendedItem item) {
        for (Class<?> type = item.getClass(); type != null; type = type.getSuperclass()) {
            final Supplier<ItemClientExt> ext = EXTS.get(type);
            if (ext != null)
                return ext.get();
        }

        throw new IllegalStateException(item.getClass().getName() + " isn't listed in " + ItemClientExts.class.getSimpleName());
    }
}
