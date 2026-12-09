package com.martelstudios.opensettings.api;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The choices of a dropdown, read again each time the page is drawn so a list that changes (the
 * installed themes) stays current.
 *
 * @param <T> the setting's value type
 */
public interface Options<T> {

    /**
     * @return the choices, in the order shown.
     */
    @Nonnull
    List<T> values();

    /**
     * @return the translation key of {@code value}'s label.
     */
    @Nonnull
    String labelKey(@Nonnull T value);

    /**
     * @return every constant of {@code type}, in declaration order.
     */
    @Nonnull
    static <E extends Enum<E>> Options<E> of(@Nonnull Class<E> type, @Nonnull Function<E, String> labelKey) {
        List<E> constants = Arrays.asList(type.getEnumConstants());
        return new Options<>() {
            @Nonnull
            @Override
            public List<E> values() {
                return constants;
            }

            @Nonnull
            @Override
            public String labelKey(@Nonnull E value) {
                return labelKey.apply(value);
            }
        };
    }

    /**
     * @param ids read on every draw
     * @param labelKey a translation key, or the id itself to show it as is
     */
    @Nonnull
    static Options<String> of(@Nonnull Supplier<List<String>> ids, @Nonnull Function<String, String> labelKey) {
        return new Options<>() {
            @Nonnull
            @Override
            public List<String> values() {
                return ids.get();
            }

            @Nonnull
            @Override
            public String labelKey(@Nonnull String value) {
                return labelKey.apply(value);
            }
        };
    }
}
