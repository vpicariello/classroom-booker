package com.github.vpicariello.model.filter;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;

/**
 * An {@link Iterator} decorator that filters values that match the {@link filter}
 * passed through the constructor.
 *
 * @param <T> the value type
 */
public class FilteredIterator<T> implements Iterator<T> {

    private final Iterator<T> iterator;
    private final Filter<T> filter;

    public FilteredIterator(@NotNull Iterator<T> iterator, @Nullable Filter<T> filter) {
        this.iterator = iterator;
        this.filter = filter;
    }

    @Override
    public boolean hasNext() {
        throw new UnsupportedOperationException("not yet implemented");
    }

    @Override
    public T next() {
        throw new UnsupportedOperationException("not yet implemented");
    }
}
