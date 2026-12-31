package com.martelstudios.opensettings.screen;

import com.martelstudios.opensettings.api.Component.Cards.Check;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * The checks of cards against the values stored now.
 *
 * @param layer whose values they edit, {@code null} for the server layer
 */
record CardChecks(@Nonnull OpenSettings settings, @Nullable UUID layer) {

    /**
     * @return whether the setting holds the check's value, whoever wrote it.
     */
    boolean checked(@Nonnull Check<?> check) {
        return check.value().equals(current(check.setting()));
    }

    /**
     * @return whether every check is checked.
     */
    boolean checked(@Nonnull List<Check<?>> checks) {
        return checks.stream().allMatch(this::checked);
    }

    /**
     * @return whether unchecking would leave the same value, the one the layer below already gives.
     */
    boolean locked(@Nonnull Check<?> check) {
        return check.off() == null && checked(check) && check.value().equals(fallback(check.setting()));
    }

    /**
     * Checks or unchecks all of {@code checks} at once, leaving alone those already so.
     *
     * @return the translation key of what went wrong, {@code null} once stored.
     */
    @Nullable
    String apply(@Nonnull List<Check<?>> checks, boolean checked) {
        SettingsDraft draft = settings.draft(layer);
        for (Check<?> check : checks) if (checked(check) != checked) change(draft, check, checked);
        return SettingsScreenEvents.save(draft, true);
    }

    private <T> void change(@Nonnull SettingsDraft draft, @Nonnull Check<T> check, boolean checked) {
        T target = checked ? check.value() : check.off();
        // Clearing rather than writing the same value keeps the setting following the layer below
        if (target == null || target.equals(fallback(check.setting()))) draft.reset(check.setting());
        else draft.set(check.setting(), target);
    }

    @Nonnull
    private <T> T current(@Nonnull Setting<T> setting) {
        return layer == null ? settings.readServer(setting) : settings.read(layer, setting);
    }

    @Nonnull
    private <T> T fallback(@Nonnull Setting<T> setting) {
        return layer == null ? setting.defaultValue() : settings.readServer(setting);
    }
}
