package com.stump.songcraft_instruments.util;

import com.google.common.base.Suppliers;

import java.util.function.Supplier;

/**
 * A value made the first time it's needed
 */
public final class Lazy<T> implements Supplier<T> {
    private final Supplier<T> supplier;

    private Lazy(final Supplier<T> supplier) {
        this.supplier = supplier;
    }

    public static <T> Lazy<T> of(final Supplier<T> supplier) {
        return new Lazy<>(Suppliers.memoize(supplier::get));
    }

    @Override
    public T get() {
        return supplier.get();
    }
}
