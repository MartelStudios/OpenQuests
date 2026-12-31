package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.opensettings.api.Component.Cards.Card;
import com.martelstudios.opensettings.api.Component.Cards.Check;
import com.martelstudios.opensettings.api.SettingsPanel;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/**
 * Draws a cards component, each check bound to the opposite of what this draw shows.
 */
record CardsView(@Nonnull CardChecks checks, @Nonnull UICommandBuilder ui, @Nonnull SettingsPanel.Buttons buttons) {

    /**
     * Fills {@code container}, an empty {@link SettingsDocuments#CARDS} document.
     */
    void draw(@Nonnull List<Card> cards, @Nonnull String container) {
        for (int index = 0; index < cards.size(); index++) {
            ui.append(container, SettingsThemes.document(SettingsDocuments.CARD));
            drawCard(cards.get(index), container + "[" + index + "]");
        }
    }

    private void drawCard(@Nonnull Card card, @Nonnull String selector) {
        ui.set(selector + " #Name.TextSpans", card.name());
        if (card.image() != null && CommonAssetRegistry.hasCommonAsset(card.image())) {
            ui.set(selector + " #Image.AssetPath", card.image())
              .set(selector + " #Image.Visible", true);
        }

        String container = selector + " #Checks";
        int index = 0;
        if (card.all() && !card.checks().isEmpty()) {
            drawCheck(container, index++, Message.translation("opensettings.screen.all"), card.checks());
        }
        for (Check<?> check : card.checks()) drawCheck(container, index++, check.label(), List.of(check));
    }

    private void drawCheck(@Nonnull String container, int index, @Nonnull Message label, @Nonnull List<Check<?>> applied) {
        String selector = container + "[" + index + "]";
        boolean checked = checks.checked(applied);
        boolean locked = applied.stream().allMatch(checks::locked);
        ui.append(container, SettingsThemes.document(SettingsDocuments.CARD_CHECK))
          .set(selector + " #Label.TextSpans", label)
          .set(selector + " #Check.Visible", checked)
          .set(selector + ".Disabled", locked);
        if (!locked) buttons.bind(selector, null, null, null, (first, second) -> Optional.ofNullable(checks.apply(applied, !checked)));
    }
}
