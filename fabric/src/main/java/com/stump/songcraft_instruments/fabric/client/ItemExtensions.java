package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.client.item.ItemClientExt;
import com.stump.songcraft_instruments.client.item.ItemClientExts;
import com.stump.songcraft_instruments.item.ExtendedItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.RenderProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps what shows each of the mod's items on the client
 */
public final class ItemExtensions {
    private static final Map<ExtendedItem, ItemClientExt> EXTENSIONS = new ConcurrentHashMap<>();
    private static final Map<ExtendedItem, RenderProvider> RENDER_PROVIDERS = new ConcurrentHashMap<>();

    private ItemExtensions() {}

    /**
     * @return How the given item is shown, or null if it's like any other
     */
    public static @Nullable ItemClientExt get(final Item item) {
        return (item instanceof ExtendedItem extended) ? get(extended) : null;
    }
    private static ItemClientExt get(final ExtendedItem item) {
        return EXTENSIONS.computeIfAbsent(item, ItemClientExts::create);
    }

    /**
     * @return What GeckoLib gets the item's renderer from
     */
    public static RenderProvider getRenderProvider(final ExtendedItem item) {
        return RENDER_PROVIDERS.computeIfAbsent(item, (key) -> new RenderProvider() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                final BlockEntityWithoutLevelRenderer renderer = get(key).getCustomRenderer();
                return (renderer == null) ? RenderProvider.super.getCustomRenderer() : renderer;
            }
        });
    }
}
