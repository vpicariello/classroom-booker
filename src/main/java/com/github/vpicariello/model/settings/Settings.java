package com.github.vpicariello.model.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * Stores the settings (ED1.6) for the application that can be changed by the operator.
 * Currently, the only setting available is the email format of a professor's email, of which
 * the domain can be set. (FI5.7)
 */
public class Settings {

    /**
     * The allowed domain pattern. Used to check if the new pattern is valid.
     */
    public static final Pattern EMAIL_DOMAIN_PATTERN = Pattern.compile("^(?!.*\\s)(?!.*@)(?!.*\\.\\.)(?!^\\.)(?!.*\\.$).+\\..+$");

    /**
     * The default domain (FI5.8). Used if no domain has been provided.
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

        if (!isEmailDomainFormatValid(domain)) {
            throw new IllegalArgumentException("Invalid domain: " + domain);
        }

        this.emailDomain = domain;
    }

    /**
     * Returns {@code true} if the email domain format is valid.
     * An email domain format is valid if it has no spaces or '@', at least a '.',
     * does not start or end with '.' and has no consecutive '.' (FI5.7)
     *
     * @param domain the domain
     * @return {@code} true if valid
     */
    public boolean isEmailDomainFormatValid(@NotNull String domain) {
        return EMAIL_DOMAIN_PATTERN.matcher(domain).matches();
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
