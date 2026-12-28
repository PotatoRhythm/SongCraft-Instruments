package com.stump.songcraft_instruments.client.platform;

import com.stump.songcraft_instruments.platform.Services;

/**
 * What the mod needs from the mod loader on the client only. Never to be touched on a dedicated server.
 */
public final class ClientServices {
    public static final IClientPlatform CLIENT = Services.load(IClientPlatform.class);

    private ClientServices() {}
}
