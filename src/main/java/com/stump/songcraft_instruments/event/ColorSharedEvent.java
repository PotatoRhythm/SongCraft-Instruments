package com.stump.songcraft_instruments.event;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.colorSet.ColorSet;
import com.stump.songcraft_instruments.util.ParticleShareUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Turns a color set code pasted in chat into a message with a button for everyone to import the set
 */
@Mod.EventBusSubscriber(modid = SCInstrumentMod.MODID)
public class ColorSharedEvent {

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        // The text as typed: chat mods may have decorated the message already
        String msg = event.getRawText();
        ServerPlayer sender = event.getPlayer();

        if (!msg.startsWith(ParticleShareUtil.PREFIX + ":")) { return; }

        event.setCanceled(true);

        var set = ParticleShareUtil.decode(msg);
        if (set == null) { return; }

        broadcastShare(sender, set, msg);
    }

    private static void broadcastShare(ServerPlayer sender, ColorSet set, String encoded) {
        Component line1 = Component.empty()
                .append(sender.getDisplayName())
                .append(Component.translatable("songcraft_instruments.color_set.shared", set.getName())
                        .withStyle(ChatFormatting.GRAY));

        Component line2 = Component.translatable("songcraft_instruments.color_set.add")
                .withStyle(style -> style
                        .withColor(ChatFormatting.DARK_GREEN)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(
                                ClickEvent.Action.RUN_COMMAND,
                                "/sccolorimport " + encoded
                        ))
                        .withHoverEvent(new HoverEvent(
                                HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("songcraft_instruments.color_set.add.hover")
                        )));

        sender.server.getPlayerList().getPlayers().forEach(player -> {
            player.sendSystemMessage(line1);
            player.sendSystemMessage(line2);
        });
    }
}
