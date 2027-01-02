package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has the Blur mod leave the game behind an instrument's screen as sharp as it does behind the chat, as players
 * look at the world while they play.
 * <p>Does what the mod does for the screens on its list of excluded ones, which its Fabric and Forge versions
 * keep differently. Skipped when the mod isn't installed.</p>
 */
@Pseudo
@Mixin(targets = "com.tterrag.blur.Blur", remap = false)
public abstract class BlurMixin {
    /** When the blur started fading in or out, not positive for no blur */
    @Shadow(remap = false)
    public static long start;
    /** The last blurred screen's class name, for the blur to fade out once it's closed. Empty for none */
    @Shadow(remap = false)
    public static String prevScreen;
    @Shadow(remap = false)
    public static boolean screenHasBackground;
    /** Whether the next blurred screen's blur is to fade in */
    @Shadow(remap = false)
    private static boolean doFade;

    @Inject(method = "onScreenChange", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void songcraft_instruments$keepInstrumentsSharp(Screen newGui, CallbackInfo ci) {
        if (!(newGui instanceof InstrumentScreen))
            return;

        start = -1;
        prevScreen = "";
        screenHasBackground = false;
        doFade = true;
        ci.cancel();
    }
}
