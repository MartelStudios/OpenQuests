package com.martelstudios.opensettings.storage.jdbc;

import javax.annotation.Nonnull;
import java.util.Locale;

/**
 * The databases whose text column type differs. Everything the backend writes is plain SQL-92, so
 * a database not named here still works through {@link #GENERIC}.
 */
public enum SqlDialect {

    POSTGRESQL("postgresql", "TEXT"),
    SQLITE("sqlite", "TEXT"),
    H2("h2", "TEXT"),

    /**
     * {@code TEXT} tops out at 64 KiB there, which a long text setting could reach.
     */
    MYSQL("mysql", "LONGTEXT"),
    MARIADB("mariadb", "LONGTEXT"),

    /**
     * A database this build has not been told about, served with plain SQL-92.
     */
    GENERIC("", "TEXT");

    private final String urlToken;
    private final String textType;

    SqlDialect(@Nonnull String urlToken, @Nonnull String textType) {
        this.urlToken = urlToken;
        this.textType = textType;
    }

    /**
     * Reads the dialect off {@code jdbc:<vendor>:…}, which is the one thing every JDBC URL agrees
     * on.
     */
    @Nonnull
    public static SqlDialect fromUrl(@Nonnull String url) {
        String lower = url.toLowerCase(Locale.ROOT);

        for (SqlDialect dialect : values()) {
            if (!dialect.urlToken.isEmpty() && lower.startsWith("jdbc:" + dialect.urlToken)) return dialect;
        }
        return GENERIC;
    }

    /**
     * @return the column type for a JSON document. Kept as text rather than a vendor's JSON type
     * so one schema serves every database; PostgreSQL casts it to {@code jsonb} in a query when a
     * server owner wants to search it.
     */
    @Nonnull
    public String getTextType() {
        return textType;
    }
}
