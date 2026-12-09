package com.martelstudios.openquests.extension.quests.item;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.BenchRequirement;
import com.hypixel.hytale.protocol.ItemResourceType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.CraftingRecipe;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.item.config.ResourceType;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collection;

/**
 * What a quest counts: one item, every item under a tag, every item of a bench category (any rune),
 * or every item of a resource type, the families recipes accept such as any flower or any raw meat.
 * Reads the same keys as the game's own objectives, plus the category.
 */
public class OpenQuestsItemFilter {

    private static final int NO_TAG = Integer.MIN_VALUE;

    public static final BuilderCodec<OpenQuestsItemFilter> CODEC = BuilderCodec.builder(OpenQuestsItemFilter.class, OpenQuestsItemFilter::new)
                                                                          .append(new KeyedCodec<>("BlockTag", Codec.STRING), (filter, tag) -> filter.blockTag = tag, filter -> filter.blockTag)
                                                                          .documentation("Matches items carrying this asset tag.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Category", Codec.STRING), (filter, category) -> filter.category = category, filter -> filter.category)
                                                                          .documentation("Matches items made by any recipe, in the item or a separate recipe asset, at a bench listing this crafting category.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("ItemId", Codec.STRING), (filter, id) -> filter.itemId = id, filter -> filter.itemId)
                                                                          .addValidator(Item.VALIDATOR_CACHE.getValidator())
                                                                          .documentation("Matches a single item asset by ID.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("ResourceTypeId", Codec.STRING), (filter, id) -> filter.resourceTypeId = id, filter -> filter.resourceTypeId)
                                                                          .addValidator(ResourceType.VALIDATOR_CACHE.getValidator())
                                                                          .documentation("Matches items belonging to this resource family.")
                                                                          .add()
                                                                          .validator((filter, results) -> {
                                                                              if (filter.blockTag == null && filter.category == null && filter.itemId == null && filter.resourceTypeId == null) {
                                                                                  results.fail("One of BlockTag, Category, ItemId or ResourceTypeId must be set");
                                                                              }
                                                                          })
                                                                          .afterDecode(filter -> {
                                                                              if (filter.blockTag != null) filter.blockTagIndex = AssetRegistry.getOrCreateTagIndex(filter.blockTag);
                                                                          })
                                                                          .documentation("Accepts items or blocks matching any configured criterion, with at least one criterion required.")
                                                                          .build();

    @Nullable
    protected String blockTag;

    protected int blockTagIndex = NO_TAG;

    @Nullable
    protected String category;

    @Nullable
    protected String itemId;

    @Nullable
    protected String resourceTypeId;

    protected OpenQuestsItemFilter() {}

    /**
     * A block is matched through the item it comes from, which shares its id.
     *
     * @param id an item id or a block type id.
     * @return whether any of the keys set accepts it.
     */
    public boolean matches(@Nullable String id) {
        if (id == null) return false;
        if (id.equals(itemId)) return true;
        if (blockTagIndex != NO_TAG && Item.getAssetMap().getKeysForTag(blockTagIndex).contains(id)) return true;

        if (category != null && isInCategory(id, CraftingRecipe.getAssetMap().getAssetMap().values())) return true;

        return resourceTypeId != null && isOfResourceType(Item.getAssetMap().getAsset(id));
    }

    /**
     * @return the single item counted, {@code null} when the quest counts a family.
     */
    @Nullable
    public String getItemId() {
        return itemId;
    }

    /**
     * @return the resource type counted, {@code null} when the quest names items another way.
     */
    @Nullable
    public String getResourceTypeId() {
        return resourceTypeId;
    }

    /**
     * @return the name a default title gives what is counted: the item's, else the resource type's,
     * else {@code null}, a tag having no name meant for players.
     */
    @Nullable
    public Message getName() {
        Item item = itemId == null ? null : Item.getAssetMap().getAsset(itemId);
        if (item != null) return item.getTranslationMessage();

        if (resourceTypeId == null || ResourceType.getAssetMap().getAsset(resourceTypeId) == null) return null;

        return Message.translation("server.resourceType." + resourceTypeId + ".name");
    }

    /**
     * Reads the recipe store, which also holds the recipes items declare: an item's own
     * {@code Categories} only place it in the creative library.
     *
     * @param id      the item made.
     * @param recipes every recipe loaded.
     * @return whether a bench lists a recipe making the item under the category.
     */
    boolean isInCategory(String id, Collection<CraftingRecipe> recipes) {
        for (CraftingRecipe recipe : recipes) {
            if (produces(recipe, id) && benchesList(recipe.getBenchRequirement())) return true;
        }
        return false;
    }

    private static boolean produces(CraftingRecipe recipe, String id) {
        MaterialQuantity primary = recipe.getPrimaryOutput();
        if (primary != null && id.equals(primary.getItemId())) return true;

        MaterialQuantity[] outputs = recipe.getOutputs();
        if (outputs == null) return false;

        for (MaterialQuantity output : outputs) {
            if (id.equals(output.getItemId())) return true;
        }
        return false;
    }

    /**
     * @param benches the benches a recipe is made at, {@code null} for none.
     */
    boolean benchesList(@Nullable BenchRequirement[] benches) {
        if (benches == null) return false;

        for (BenchRequirement bench : benches) {
            if (bench.categories != null && Arrays.asList(bench.categories).contains(category)) return true;
        }
        return false;
    }

    private boolean isOfResourceType(@Nullable Item item) {
        ItemResourceType[] types = item == null ? null : item.getResourceTypes();
        if (types == null) return false;

        for (ItemResourceType type : types) {
            if (resourceTypeId.equals(type.id)) return true;
        }

        return false;
    }
}
