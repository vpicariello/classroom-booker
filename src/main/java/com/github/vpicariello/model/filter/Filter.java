package com.github.vpicariello.model.filter;

import org.jetbrains.annotations.NotNull;

/**
 * @author Vincenzo
 * @brief Filters values of type {@link T}.
 * @see FilteredIterator
 */
@FunctionalInterface
public interface Filter<T> {

    /**
     * Returns a new filter that filters values that match all of the
     * filters passed as arguments.
     *
     * @param filters the filters
     * @param <T>     the type
     * @return the new filter
     */
    @SafeVarargs
    static <T> Filter<T> and(@NotNull Filter<T> @NotNull ... filters) {
        throw new UnsupportedOperationException("not yet implemented");
    }

    /**
     * Returns a new filter that filters values that match any of the
     * filters passed as arguments.
     *
     * @param filters the filters
     * @param <T>     the type
     * @return the new filter
     */
    @SafeVarargs
    static <T> Filter<T> or(@NotNull Filter<T> @NotNull ... filters) {
        throw new UnsupportedOperationException("not yet implemented");
    }

    static <T> Filter<T> not(Filter<T> filter) {
        throw new UnsupportedOperationException("not yet implemented");
    }


    /**
     * Returns {@code true} if the argument matches the filter.
     *
     * @param value the value
     * @return {@link true} if matches
     */
    boolean matches(T value);

}
