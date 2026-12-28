package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.platform.Services;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * An item rendered by GeckoLib, with the renderer of its {@link com.stump.songcraft_instruments.client.item.ItemClientExt}
 */
public interface AnimatedItem extends GeoItem, ExtendedItem {

    // The next two override methods that only Fabric's GeckoLib has, which is how it gets to an item's renderer

    default void createRenderer(final Consumer<Object> consumer) {
        consumer.accept(getRenderProvider().get());
    }
    default Supplier<Object> getRenderProvider() {
        return Services.PLATFORM.getRenderProvider(this);
    }
}
