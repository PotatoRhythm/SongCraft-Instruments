package com.stump.songcraft_instruments.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;

public class ModCommands {

    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
        ScRecordCommand.register(dispatcher);
    }

}
