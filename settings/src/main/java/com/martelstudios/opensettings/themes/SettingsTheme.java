package com.martelstudios.opensettings.themes;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.codec.validation.Validators;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A theme of the settings screen as a pack writes it, read from {@code OpenSettings/Themes/}: the
 * contract it was written for and the documents it replaces.
 */
public class SettingsTheme implements JsonAssetWithMap<String, DefaultAssetMap<String, SettingsTheme>> {

    public static final AssetBuilderCodec<String, SettingsTheme> CODEC = AssetBuilderCodec.builder(SettingsTheme.class, SettingsTheme::new, Codec.STRING, (theme, id) -> theme.id = id, theme -> theme.id, (theme, data) -> theme.data = data, theme -> theme.data)
                                                                                         .append(new KeyedCodec<>("Contract", Codec.INTEGER), (theme, contract) -> theme.contract = contract, theme -> theme.contract)
                                                                                         .addValidator(Validators.nonNull())
                                                                                         .documentation("Version of the settings screen documents this theme was written for.")
                                                                                         .add()
                                                                                         .append(new KeyedCodec<>("Documents", new MapCodec<>(Codec.STRING, HashMap<String, String>::new)), (theme, documents) -> theme.documents = Map.copyOf(documents), theme -> theme.documents)
                                                                                         .documentation("UI document path by key; keys left out keep the Classic document.")
                                                                                         .add()
                                                                                         .append(new KeyedCodec<>("Image", Codec.STRING), (theme, image) -> theme.image = image, theme -> theme.image)
                                                                                         .documentation("Preview shown on the theme's card, a path under Common such as Icons/MyPack/Theme.png.")
                                                                                         .add()
                                                                                         .append(new KeyedCodec<>("Applies", new MapCodec<>(Codec.STRING, LinkedHashMap<String, String>::new)), (theme, applies) -> theme.applies = Collections.unmodifiableMap(applies), theme -> theme.applies)
                                                                                         .documentation("Value the theme gives the server settings of other mods, by setting id such as openquests:theme.hud. The theme's card shows a check for each one installed.")
                                                                                         .add()
                                                                                         .documentation("Dresses the settings screen with UI documents of its own.")
                                                                                         .build();

    protected String id;
    protected AssetExtraInfo.Data data;
    protected Integer contract;
    protected Map<String, String> documents = Map.of();

    protected String image;
    protected Map<String, String> applies = Map.of();

    protected SettingsTheme() {}

    SettingsTheme(int contract, @Nonnull Map<String, String> documents) {
        this.contract = contract;
        this.documents = documents;
    }

    SettingsTheme(@Nonnull String id, @Nonnull Map<String, String> documents, @Nonnull Map<String, String> applies) {
        this(SettingsDocuments.CONTRACT, documents);
        this.id = id;
        this.applies = applies;
    }

    @Override
    public String getId() {
        return id;
    }

    /**
     * @return the contract the theme was written for, 0 when it names none.
     */
    public int getContract() {
        return contract == null ? 0 : contract;
    }

    /**
     * @return the documents the theme replaces, by key.
     */
    @Nonnull
    public Map<String, String> getDocuments() {
        return documents;
    }

    /**
     * @return whether the settings screen draws any of its documents.
     */
    public boolean dressesScreen() {
        return getContract() == SettingsDocuments.CONTRACT && !documents.isEmpty();
    }

    /**
     * @return the preview of the theme's card, a path under {@code Common/}, or {@code null}.
     */
    @Nullable
    public String getImage() {
        return image;
    }

    /**
     * @return the value the theme gives the server settings of other mods, by setting id, in the order written.
     */
    @Nonnull
    public Map<String, String> getApplies() {
        return applies;
    }

    /**
     * @return the store every pack's settings themes are loaded into.
     */
    public static AssetStore<String, SettingsTheme, DefaultAssetMap<String, SettingsTheme>> getAssetStore() {
        return AssetRegistry.getAssetStore(SettingsTheme.class);
    }

    /**
     * @return the loaded settings themes, by id.
     */
    public static DefaultAssetMap<String, SettingsTheme> getAssetMap() {
        return getAssetStore().getAssetMap();
    }
}
