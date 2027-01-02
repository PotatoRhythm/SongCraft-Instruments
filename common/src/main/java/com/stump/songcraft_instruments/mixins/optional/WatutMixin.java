package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.compat.watut.WatutCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has What Are They Up To leave this mod's screens out. It shows a copy of a player's open screen floating in front of
 * them, and has them point and look at it once everything else has posed them, instead of in the pose they play in.
 * <p>The chat opened over an instrument is still shown as any other chat is. Skipped when the mod isn't installed.</p>
 */
@Pseudo
@Mixin(targets = "com.corosus.watut.PlayerStatusManagerClient", remap = false)
public abstract class WatutMixin {
    @Unique
    private static final String SONGCRAFT_INSTRUMENTS$PACKAGE = "com.stump.songcraft_instruments.";

    /**
     * Tells the other players that no screen is open while one of this mod's is. They then don't see it even without
     * this mixin, and no pictures of it are sent to them.
     */
    @Inject(method = "sendGuiStatus(Lcom/corosus/watut/PlayerStatus$PlayerGuiState;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void songcraft_instruments$hideScreen(@Coerce Enum<?> state, CallbackInfo ci) {
        if (state.name().equals("NONE") || !songcraft_instruments$isOwnScreenOpen())
            return;

        for (final Object none : state.getDeclaringClass().getEnumConstants()) {
            if (((Enum<?>) none).name().equals("NONE") && songcraft_instruments$call("sendGuiStatus", state.getDeclaringClass(), none))
                ci.cancel();
        }
    }

    /**
     * With no screen known to be open, using this mod's would count as being away.
     * Notes count on their own, see {@link WatutCompat}.
     */
    @Inject(method = { "onMouse", "onKey" }, at = @At("HEAD"), remap = false, require = 0)
    private void songcraft_instruments$notAway(CallbackInfo ci) {
        if (songcraft_instruments$isOwnScreenOpen())
            songcraft_instruments$call("onAction", null, null);
    }

    @Inject(method = "setupRotationsHook", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void songcraft_instruments$keepPlayingPose(EntityModel<?> model, Entity entity, float limbSwing, float limbSwingAmount,
                                                       float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if ((entity instanceof Player player) && InstrumentOpenProvider.isOpen(player))
            ci.cancel();
    }

    @Unique
    private static boolean songcraft_instruments$isOwnScreenOpen() {
        final Screen screen = Minecraft.getInstance().screen;
        return (screen != null) && !(screen instanceof ChatScreen)
            && screen.getClass().getName().startsWith(SONGCRAFT_INSTRUMENTS$PACKAGE);
    }

    /**
     * Calls a method of the other mod by name, as its types aren't there to compile against.
     * @param argumentType The type of the method's only argument, or {@code null} if it has none
     * @return Whether it was called
     */
    @Unique
    private boolean songcraft_instruments$call(final String method, final Class<?> argumentType, final Object argument) {
        try {
            if (argumentType == null)
                getClass().getMethod(method).invoke(this);
            else
                getClass().getMethod(method, argumentType).invoke(this, argument);
            return true;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
