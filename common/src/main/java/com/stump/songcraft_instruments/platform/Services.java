package com.stump.songcraft_instruments.platform;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.platform.network.INetworkPlatform;

import java.util.ServiceLoader;

/**
 * What the mod needs from the mod loader it runs on. Each loader's project implements these,
 * and lists its implementations in its {@code META-INF/services}.
 * @see com.stump.songcraft_instruments.client.platform.ClientServices
 */
public final class Services {
    public static final IPlatform PLATFORM = load(IPlatform.class);
    public static final INetworkPlatform NETWORK = load(INetworkPlatform.class);

    private Services() {}

    public static <T> T load(final Class<T> service) {
        // Looked up from the mod's own class loader: the thread's may be another's, depending on who gets here first
        final T loaded = ServiceLoader.load(service, Services.class.getClassLoader()).findFirst()
            .orElseThrow(() -> new IllegalStateException("No implementation of " + service.getName() + " for this mod loader"));
        SCInstrumentMod.LOGGER.debug("Loaded {} for service {}", loaded, service);
        return loaded;
    }
}
