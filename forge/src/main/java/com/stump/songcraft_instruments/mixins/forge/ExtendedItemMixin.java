package com.stump.songcraft_instruments.mixins.forge;

import com.stump.songcraft_instruments.client.item.ItemClientExt;
import com.stump.songcraft_instruments.forge.client.ForgeItemExtensions;
import com.stump.songcraft_instruments.item.DrumsetBlockItem;
import com.stump.songcraft_instruments.item.ExtendedItem;
import com.stump.songcraft_instruments.item.InstrumentItem;
import com.stump.songcraft_instruments.item.KeyboardBlockItem;
import com.stump.songcraft_instruments.item.KotoBlockItem;
import com.stump.songcraft_instruments.item.MicrophoneStandBlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Consumer;

/**
 * Has Forge show the mod's items the way their {@link ItemClientExt} does.
 * Lists every class directly implementing {@link ExtendedItem}
 */
@Mixin({InstrumentItem.class, KotoBlockItem.class, KeyboardBlockItem.class, DrumsetBlockItem.class, MicrophoneStandBlockItem.class})
public abstract class ExtendedItemMixin extends Item {
    private ExtendedItemMixin(final Properties properties) {
        super(properties);
    }

    // Overrides Forge's, which only calls it on the client
    @Override
    public void initializeClient(final Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ForgeItemExtensions.of((ExtendedItem) this));
    }
}
