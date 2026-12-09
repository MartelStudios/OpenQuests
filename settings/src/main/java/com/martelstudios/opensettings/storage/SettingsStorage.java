package com.martelstudios.opensettings.storage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

/**
 * Where setting values are kept, as JSON text by setting id. Knows nothing of types or layers:
 * a put touches one value alone, so servers sharing a database never write back each other's
 * stale values.
 */
public interface SettingsStorage extends AutoCloseable {

    /**
     * @return the server values of one mod, empty when it never saved any.
     */
    @Nonnull
    Map<String, String> loadServer(@Nonnull String namespace);

    /**
     * @return every value one player chose, all mods together, empty when they chose none.
     */
    @Nonnull
    Map<String, String> loadPlayer(@Nonnull UUID player);

    /**
     * Stores one server value of a mod, or removes it when {@code json} is {@code null}.
     */
    void putServer(@Nonnull String namespace, @Nonnull String settingId, @Nullable String json);

    /**
     * Stores one value a player chose, or removes it when {@code json} is {@code null}.
     */
    void putPlayer(@Nonnull UUID player, @Nonnull String settingId, @Nullable String json);

    @Override
    void close();
}
