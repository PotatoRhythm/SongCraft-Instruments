package com.stump.songcraft_instruments.event;

/**
 * The mod's own events. Their listeners are registered in {@link CommonHooks} and, for those of the client,
 * in {@link com.stump.songcraft_instruments.client.ClientHooks}.
 */
public final class ModEvents {
    public static final EventHook<NoteSoundPlayedEvent> NOTE_SOUND_PLAYED = new EventHook<>();
    public static final EventHook<HeldNoteSoundPlayedEvent> HELD_NOTE_SOUND_PLAYED = new EventHook<>();
    /**
     * A note of any kind, posted after the specific kind's own listeners were called
     */
    public static final EventHook<InstrumentPlayedEvent<?>> INSTRUMENT_PLAYED = new EventHook<>();

    public static final EventHook<InstrumentOpenStateChangedEvent> INSTRUMENT_OPEN_STATE_CHANGED = new EventHook<>();

    public static final EventHook<EntityInteractEvent> ENTITY_INTERACT = new EventHook<>();

    private ModEvents() {}

    public static void post(final NoteSoundPlayedEvent event) {
        NOTE_SOUND_PLAYED.post(event);
        INSTRUMENT_PLAYED.post(event);
    }
    public static void post(final HeldNoteSoundPlayedEvent event) {
        HELD_NOTE_SOUND_PLAYED.post(event);
        INSTRUMENT_PLAYED.post(event);
    }
    public static void post(final InstrumentOpenStateChangedEvent event) {
        INSTRUMENT_OPEN_STATE_CHANGED.post(event);
    }
    public static void post(final EntityInteractEvent event) {
        ENTITY_INTERACT.post(event);
    }
}
