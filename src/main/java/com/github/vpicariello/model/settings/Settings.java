package com.github.vpicariello.model.settings;

import org.jetbrains.annotations.NotNull;

/**
 * Stores the settings (E.D. 1.6) for the application that can be changed by the operator.
 * Currently, the only setting available is the email format of a professor's email, of which
 * the domain can be set. (F.I. 5.7)
 */
public class Settings {

    /**
     * The default domain (F.I. 5.8). Used if no domain has been provided.
     */
    public static final String DEFAULT_DOMAIN = "unisa.it";


    /**
     * Sets the domain to the {@code domain} argument.
     *
     * @param domain the domain
     * @pre domain != null
     * @post the domain has changed to the argument domain
     */
    public void setEmailDomain(@NotNull String domain) {
        throw new UnsupportedOperationException("not yet implemented");
    }

    /**
     * Returns the email domain.
     *
     * @return the domain
     */
    @NotNull
    public String getEmailDomain() {
        throw new UnsupportedOperationException("not yet implemented");
    }
}
