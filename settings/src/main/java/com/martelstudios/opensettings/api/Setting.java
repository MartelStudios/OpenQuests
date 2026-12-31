package com.martelstudios.opensettings.api;

import com.hypixel.hytale.codec.Codec;

import javax.annotation.Nonnull;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * A typed setting a mod declares: who owns it, who its value belongs to, how it is stored and what
 * it is worth when nobody chose. Identified by its namespace and key only, so declaring it again
 * after a reload names the same stored value.
 *
 * @param <T> the value type
 */
public final class Setting<T> {

    private final String namespace;
    private final String key;
    private final SettingScope scope;
    private final Codec<T> codec;
    private final T defaultValue;
    private final Predicate<T> validator;

    private Setting(@Nonnull String namespace, @Nonnull String key, @Nonnull SettingScope scope, @Nonnull Codec<T> codec, @Nonnull T defaultValue, @Nonnull Predicate<T> validator) {
        if (namespace.isBlank()) throw new IllegalArgumentException("Blank setting namespace");
        if (key.isBlank()) throw new IllegalArgumentException("Blank setting key in " + namespace);
        // The id joins both with a colon, so a colon in either would make two settings read as one
        if (namespace.contains(":") || key.contains(":")) throw new IllegalArgumentException("Colon in setting " + namespace + "/" + key);

        this.namespace = namespace;
        this.key = key;
        this.scope = scope;
        this.codec = Objects.requireNonNull(codec);
        this.defaultValue = Objects.requireNonNull(defaultValue);
        this.validator = validator;
    }

    /**
     * Declares a setting with one value for the whole server.
     */
    @Nonnull
    public static <T> Setting<T> server(@Nonnull String namespace, @Nonnull String key, @Nonnull Codec<T> codec, @Nonnull T defaultValue) {
        return new Setting<>(namespace, key, SettingScope.SERVER, codec, defaultValue, value -> true);
    }

    /**
     * Declares a setting with a value per player, falling back to a server default admins edit.
     */
    @Nonnull
    public static <T> Setting<T> player(@Nonnull String namespace, @Nonnull String key, @Nonnull Codec<T> codec, @Nonnull T defaultValue) {
        return new Setting<>(namespace, key, SettingScope.PLAYER, codec, defaultValue, value -> true);
    }

    /**
     * @return a copy refusing every value {@code validator} rejects, on top of what this one refuses.
     */
    @Nonnull
    public Setting<T> validatedBy(@Nonnull Predicate<T> validator) {
        return new Setting<>(namespace, key, scope, codec, defaultValue, this.validator.and(validator));
    }

    /**
     * @return whether {@code value} may be stored.
     */
    public boolean accepts(@Nonnull T value) {
        return validator.test(value);
    }

    /**
     * @return {@code namespace:key}, the name the value is stored under.
     */
    @Nonnull
    public String id() {
        return namespace + ":" + key;
    }

    /**
     * @return the owning mod, which the change event is keyed on.
     */
    @Nonnull
    public String namespace() {
        return namespace;
    }

    /**
     * @return the setting's name inside its namespace.
     */
    @Nonnull
    public String key() {
        return key;
    }

    /**
     * @return the translation key of the setting's label, by the convention every mod follows.
     */
    @Nonnull
    public String labelKey() {
        return namespace + ".settings." + key;
    }

    /**
     * @return who the value belongs to.
     */
    @Nonnull
    public SettingScope scope() {
        return scope;
    }

    /**
     * @return how the value is stored.
     */
    @Nonnull
    public Codec<T> codec() {
        return codec;
    }

    /**
     * @return the value when neither a player nor the server chose one.
     */
    @Nonnull
    public T defaultValue() {
        return defaultValue;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Setting<?> setting && setting.id().equals(id());
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }

    @Override
    public String toString() {
        return id();
    }
}
