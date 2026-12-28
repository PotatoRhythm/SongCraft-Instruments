package com.stump.songcraft_instruments.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CColorSetConfirmationPacket;
import com.stump.songcraft_instruments.util.ParticleShareUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class ColorSetImportCommand {

    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("sccolorimport")
                    .then(Commands.argument("encoded", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                CommandSourceStack source = ctx.getSource();
                                ServerPlayer player = source.getPlayer();
                                if (player == null) { return 0; }

                                String encoded = StringArgumentType.getString(ctx, "encoded");
                                if (!encoded.startsWith(ParticleShareUtil.PREFIX + ":")) { return 0; }

                                SCPacketHandler.sendToClient(new S2CColorSetConfirmationPacket(encoded), player);

                                return 1;
                            })
                    )
        );
    }
}