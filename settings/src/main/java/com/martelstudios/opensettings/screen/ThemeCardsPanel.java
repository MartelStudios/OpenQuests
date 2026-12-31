package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.api.SettingsPanel;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;
import com.martelstudios.opensettings.themes.ThemeCard;
import com.martelstudios.opensettings.themes.ThemeCards;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/**
 * Draws a card per theme, whose boxes apply at once.
 */
public record ThemeCardsPanel(@Nonnull ThemeCards themes) implements SettingsPanel {

    // Layout only, so no theme replaces it
    private static final String DOCUMENT = "OpenSettings/ThemeCards.ui";
    private static final String CARDS = "#ThemeCards";

    /** Binds each box to the opposite of what this draw shows. */
    @Override
    public void render(@Nonnull PlayerRef player, @Nonnull UICommandBuilder ui, @Nonnull String container, @Nonnull Buttons buttons) {
        ui.append(container, DOCUMENT);
        List<ThemeCard> cards = themes.list();
        for (int index = 0; index < cards.size(); index++) drawCard(cards.get(index), CARDS + "[" + index + "]", ui, buttons);
    }

    private void drawCard(@Nonnull ThemeCard card, @Nonnull String selector, @Nonnull UICommandBuilder ui, @Nonnull Buttons buttons) {
        ui.append(CARDS, SettingsThemes.document(SettingsDocuments.THEME_CARD))
          .set(selector + " #Name.TextSpans", Message.raw(card.theme()));
        if (card.image() != null && CommonAssetRegistry.hasCommonAsset(card.image())) {
            ui.set(selector + " #Image.AssetPath", card.image())
              .set(selector + " #Image.Visible", true);
        }
        if (card.boxes().isEmpty()) return;

        String boxes = selector + " #Boxes";
        drawBox(boxes, 0, "opensettings.themes.all", card.checked(), card.locked(), card.boxes(), ui, buttons);
        for (int index = 0; index < card.boxes().size(); index++) {
            ThemeCard.Box box = card.boxes().get(index);
            drawBox(boxes, index + 1, box.labelKey(), box.checked(), box.locked(), List.of(box), ui, buttons);
        }
    }

    private void drawBox(@Nonnull String container, int index, @Nonnull String labelKey, boolean checked, boolean locked, @Nonnull List<ThemeCard.Box> applied,
                         @Nonnull UICommandBuilder ui, @Nonnull Buttons buttons) {
        String selector = container + "[" + index + "]";
        ui.append(container, SettingsThemes.document(SettingsDocuments.THEME_BOX))
          .set(selector + " #Label.TextSpans", Message.translation(labelKey))
          .set(selector + " #Check.Visible", checked)
          .set(selector + ".Disabled", locked);
        if (locked) return;

        buttons.bind(selector, null, null, null, (first, second) -> {
            themes.apply(applied, !checked);
            return Optional.empty();
        });
    }
}
