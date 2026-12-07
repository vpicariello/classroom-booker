package com.github.vpicariello.model.filter;

import org.jetbrains.annotations.NotNull;

/**
 * Filters values of type {@link T}.
 *
 * @author Vincenzo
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
     * @pre all of the filters != null
     * @post the filter is the logic AND of the filter arguments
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
     * @pre all of the filters != null
     * @post the filter is the logic OR of the filter arguments
     */
    @SafeVarargs
    static <T> Filter<T> or(@NotNull Filter<T> @NotNull ... filters) {
        throw new UnsupportedOperationException("not yet implemented");
    }

    /**
     * Returns a new filter that filters the values opposite to the
     * original filter.
     *
     * @param filter the filter
     * @param <T>    the filter type
     * @return the opposite filter
     * @pre filter != null
     * @post the filter is the logic NOT of the filter argument
     */
    static <T> Filter<T> not(Filter<T> filter) {
        throw new UnsupportedOperationException("not yet implemented");
    }


    /**
     * Returns {@code true} if the argument matches the filter.
     *
     * @pre value != null
     *
     * @param value the value
     * @return {@link true} if matches
     */
    boolean matches(@NotNull T value);

}
