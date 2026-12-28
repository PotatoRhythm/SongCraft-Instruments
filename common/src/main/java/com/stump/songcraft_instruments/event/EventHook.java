package com.stump.songcraft_instruments.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Something that happens in the mod, and what is to be told of it
 * @param <T> The event passed to the listeners
 */
public final class EventHook<T> {
    private final List<Consumer<? super T>> listeners = new CopyOnWriteArrayList<>();

    /**
     * Adds a listener, called after those already added
     */
    public void register(final Consumer<? super T> listener) {
        listeners.add(listener);
    }

    public void post(final T event) {
        for (final Consumer<? super T> listener : listeners)
            listener.accept(event);
    }
}
