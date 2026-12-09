package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.codec.validation.Validators;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * A theme as a pack writes it: the display it dresses, the contract it was written for, and the
 * documents it replaces. One store per screen, so a journal and a HUD theme may share an id.
 */
public abstract class OpenQuestTheme<T extends OpenQuestTheme<T>> implements JsonAssetWithMap<String, DefaultAssetMap<String, T>> {

    protected String id;
    protected AssetExtraInfo.Data data;
    protected String display;
    protected Integer contract;
    protected Map<String, String> documents = Map.of();

    /**
     * The codec every screen's themes share, built for that screen's class.
     */
    protected static <T extends OpenQuestTheme<T>> AssetBuilderCodec<String, T> codec(@Nonnull Class<T> type, @Nonnull Supplier<T> factory, @Nonnull String description) {
        return codec(type, factory, description, UnaryOperator.identity());
    }

    /**
     * Same, with the fields only that screen's themes have.
     */
    protected static <T extends OpenQuestTheme<T>> AssetBuilderCodec<String, T> codec(@Nonnull Class<T> type, @Nonnull Supplier<T> factory, @Nonnull String description,
                                                                                    @Nonnull UnaryOperator<AssetBuilderCodec.Builder<String, T>> fields) {
        return fields.apply(AssetBuilderCodec.builder(type, factory, Codec.STRING, (theme, id) -> theme.id = id, theme -> theme.id, (theme, data) -> theme.data = data, theme -> theme.data)
                                .append(new KeyedCodec<>("Display", Codec.STRING), (theme, display) -> theme.display = display, theme -> theme.display)
                                .addValidator(Validators.nonNull())
                                .documentation("Id of the display this theme dresses, such as Classic.")
                                .add()
                                .append(new KeyedCodec<>("Contract", Codec.INTEGER), (theme, contract) -> theme.contract = contract, theme -> theme.contract)
                                .addValidator(Validators.nonNull())
                                .documentation("Version of the display's documents this theme was written for.")
                                .add()
                                .append(new KeyedCodec<>("Documents", new MapCodec<>(Codec.STRING, HashMap<String, String>::new)), (theme, documents) -> theme.documents = Map.copyOf(documents), theme -> theme.documents)
                                .documentation("UI document path by key; keys left out keep the display's own document.")
                                .add())
                     .documentation(description)
                     .build();
    }

    @Override
    public String getId() {
        return id;
    }

    /**
     * @return the theme as the catalog reads it.
     */
    @Nonnull
    public ThemeDeclaration toDeclaration() {
        return new ThemeDeclaration(id, display, contract == null ? 0 : contract, documents);
    }
}
