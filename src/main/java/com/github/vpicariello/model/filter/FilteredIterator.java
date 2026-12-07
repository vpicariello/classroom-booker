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

    /**
     * The {@link Iterator} that is decorated
     */
    private final Iterator<T> iterator;

    /**
     * The {@link Filter} used to filter out values of the original iterator
     */
    private final Filter<T> filter;

    /**
     * Creates a new iterator
     *
     * @param iterator the original iterator
     * @param filter   the filter
     * @pre iterator != null
     */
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
