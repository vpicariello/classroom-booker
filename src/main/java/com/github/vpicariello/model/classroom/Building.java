/**
 * @file Building.java
 * @brief Campus buildings where university classrooms are located (ED1.1, FI1.14).
 */
package com.github.vpicariello.model.classroom;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @brief Fixed set of university buildings hosting bookable classrooms.
 *
 * @see Classroom
 */
public enum Building {

    /** @brief Building A. */
    A,
    /** @brief Building B. */
    B,
    /** @brief Building C. */
    C,
    /** @brief Building D. */
    D,
    /** @brief Building E. */
    E,
    /** @brief Building E1. */
    E1,
    /** @brief Building E2. */
    E2,
    /** @brief Building F. */
    F;

    /** @brief Unmodifiable list of all enum values, cached to avoid repeated array allocations. */
    public static final List<Building> VALUES = Collections.unmodifiableList(Arrays.asList(values()));
}
