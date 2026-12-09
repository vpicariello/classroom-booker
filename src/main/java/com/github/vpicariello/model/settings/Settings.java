package com.github.vpicariello.model.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
     * The allowed email domain of the professors
     */
    private String emailDomain;


    public Settings(@NotNull String emailDomain) {
        this.emailDomain = emailDomain;
    }

    public Settings() {
        this(DEFAULT_DOMAIN);
    }


    /**
     * Sets the domain to the {@code domain} argument.
     * If {@code domain} is null, the domain is set to {@link DEFAULT_DOMAIN}.
     *
     * @param domain the domain
     * @pre {@code domain != null && domain.trim().isEmpty() == false}
     * @post the domain has changed to the {@code domain} argument
     */
    public void setEmailDomain(@Nullable String domain) {
        if (domain == null) {
            this.emailDomain = DEFAULT_DOMAIN;
            return;
        }

        String trim = domain.trim();
        if (trim.isEmpty()) {
            throw new IllegalArgumentException("Domain cannot be a blank string.");
        }

        this.emailDomain = domain;
    }

    /**
     * Returns the email domain.
     *
     * @return the domain
     * @post the returned value is not null.
     */
    @NotNull
    public String getEmailDomain() {
        return emailDomain;
    }
}
