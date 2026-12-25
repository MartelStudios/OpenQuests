package com.martelstudios.openmenu.themes;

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
import java.util.HashMap;
import java.util.Map;

/**
 * A theme of the menu as a pack writes it, read from {@code OpenMenu/Themes/}: the
 * contract it was written for and the documents it replaces.
 */
public class MenuTheme implements JsonAssetWithMap<String, DefaultAssetMap<String, MenuTheme>> {

    public static final AssetBuilderCodec<String, MenuTheme> CODEC = AssetBuilderCodec.builder(MenuTheme.class, MenuTheme::new, Codec.STRING, (theme, id) -> theme.id = id, theme -> theme.id, (theme, data) -> theme.data = data, theme -> theme.data)
                                                                                         .append(new KeyedCodec<>("Contract", Codec.INTEGER), (theme, contract) -> theme.contract = contract, theme -> theme.contract)
                                                                                         .addValidator(Validators.nonNull())
                                                                                         .documentation("Version of the menu documents this theme was written for.")
                                                                                         .add()
                                                                                         .append(new KeyedCodec<>("Documents", new MapCodec<>(Codec.STRING, HashMap<String, String>::new)), (theme, documents) -> theme.documents = Map.copyOf(documents), theme -> theme.documents)
                                                                                         .documentation("UI document path by key; keys left out keep the Classic document.")
                                                                                         .add()
                                                                                         .documentation("Dresses the menu with UI documents of its own.")
                                                                                         .build();

    protected String id;
    protected AssetExtraInfo.Data data;
    protected Integer contract;
    protected Map<String, String> documents = Map.of();

    protected MenuTheme() {}

    MenuTheme(int contract, @Nonnull Map<String, String> documents) {
        this.contract = contract;
        this.documents = documents;
    }

    @Override
    @Nonnull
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
     * @return the store every pack's menu themes are loaded into.
     */
    @Nonnull
    public static AssetStore<String, MenuTheme, DefaultAssetMap<String, MenuTheme>> getAssetStore() {
        return AssetRegistry.getAssetStore(MenuTheme.class);
    }

    /**
     * @return the loaded menu themes, by id.
     */
    @Nonnull
    public static DefaultAssetMap<String, MenuTheme> getAssetMap() {
        return getAssetStore().getAssetMap();
    }
}
