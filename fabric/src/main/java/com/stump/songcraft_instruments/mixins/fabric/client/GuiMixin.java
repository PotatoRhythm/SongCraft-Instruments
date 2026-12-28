package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.stump.songcraft_instruments.client.ClientHooks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/ChatComponent;render(Lnet/minecraft/client/gui/GuiGraphics;III)V"))
    private boolean songcraft_instruments$showsChat(final ChatComponent chat, final GuiGraphics gui, final int tick,
                                                    final int mouseX, final int mouseY) {
        return !ClientHooks.hidesHudChat();
    }
}
