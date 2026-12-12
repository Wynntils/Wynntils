/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.itemrecord.type;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.encoding.type.EncodingSettings;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.ErrorOr;
import java.lang.reflect.Type;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.Unit;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.TooltipDisplay;

public final class SavedItem implements Comparable<SavedItem> {
    // This is the encoding settings used to encode the item when it was saved
    // We cannot let users not save extended identification and share item name as it would break the item if the API
    // changes
    private static final EncodingSettings SAVED_ITEM_ENCODING_SETTINGS = new EncodingSettings(true, true);
    // We did not store the data version prior to 26.4, so assume all unversioned stacks are from the previous version
    // we used, 1.21.11
    private static final int UNVERSIONED_ITEM_STACK_DATA_VERSION = 4671;

    private final String base64;
    private final Set<String> categories;
    private final JsonElement itemStackJson;
    private final int itemStackDataVersion;
    private final ItemStackInfo legacyItemStack;

    private SavedItem(
            String base64,
            Set<String> categories,
            JsonElement itemStackJson,
            int itemStackDataVersion,
            ItemStackInfo legacyItemStack) {
        this.base64 = base64;
        this.categories = categories;
        this.itemStackJson = itemStackJson;
        this.itemStackDataVersion = itemStackDataVersion;
        this.legacyItemStack = legacyItemStack;
    }

    public static SavedItem create(WynnItem wynnItem, Set<String> categories, ItemStack itemStack) {
        ErrorOr<EncodedByteBuffer> errorOrEncodedByteBuffer =
                Models.ItemEncoding.encodeItem(wynnItem, SAVED_ITEM_ENCODING_SETTINGS);

        if (errorOrEncodedByteBuffer.hasError()) {
            throw new IllegalArgumentException(
                    "Tried to construct a SavedItem with unencodable WynnItem: " + errorOrEncodedByteBuffer.getError());
        }

        // Capture the stack while the connection and its registries are still available.
        ClientPacketListener connection = McUtils.mc().getConnection();
        JsonElement itemStackJson = ItemStack.CODEC
                .encodeStart(
                        connection == null
                                ? JsonOps.INSTANCE
                                : RegistryOps.create(JsonOps.INSTANCE, connection.registryAccess()),
                        itemStack)
                .getOrThrow(error -> new JsonParseException("Failed to encode saved ItemStack: " + error));

        return new SavedItem(
                errorOrEncodedByteBuffer.getValue().toBase64String(),
                categories,
                itemStackJson,
                currentDataVersion(),
                null);
    }

    public String base64() {
        return base64;
    }

    public Set<String> categories() {
        return categories;
    }

    public ItemStack itemStack(HolderGetter.Provider registries) {
        if (itemStackJson != null) {
            return ItemStack.CODEC
                    .parse(RegistryOps.create(JsonOps.INSTANCE, registries), itemStackJson)
                    .resultOrPartial(error -> WynntilsMod.warn("Failed to decode saved ItemStack: " + error))
                    .orElse(ItemStack.EMPTY);
        }

        if (legacyItemStack == null) return ItemStack.EMPTY;

        ItemStack itemStack = new ItemStack(Item.byId(legacyItemStack.itemId()), 1);
        DataComponentMap.Builder componentsBuilder = DataComponentMap.builder()
                .set(DataComponents.DAMAGE, legacyItemStack.damage())
                .set(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);

        if (legacyItemStack.color() != -1) {
            componentsBuilder.set(DataComponents.DYED_COLOR, new DyedItemColor(legacyItemStack.color()));
        }

        itemStack.applyComponents(componentsBuilder.build());
        return itemStack;
    }

    /**
     * @return The wynnItem represented by this SavedItem
     * Note that this can't be done during deserialization because the models might not have finished loading yet
     */
    public WynnItem wynnItem() {
        ErrorOr<WynnItem> errorOrWynnItem =
                Models.ItemEncoding.decodeItem(EncodedByteBuffer.fromBase64String(base64), null);

        if (errorOrWynnItem.hasError()) {
            throw new IllegalStateException(
                    "Tried to decode a SavedItem with unencodable WynnItem: " + errorOrWynnItem.getError());
        }

        return errorOrWynnItem.getValue();
    }

    @Override
    public int compareTo(SavedItem other) {
        return this.base64.compareTo(other.base64);
    }

    private static int currentDataVersion() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    public static class SavedItemSerializer implements JsonSerializer<SavedItem>, JsonDeserializer<SavedItem> {
        @Override
        public SavedItem deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject jsonObject = json.getAsJsonObject();

            // Get base64 from jsonObject
            String base64 = jsonObject.get("base64").getAsString();

            // Get categories from jsonObject
            Set<String> categories = context.deserialize(jsonObject.get("categories"), Set.class);

            if (jsonObject.has("itemStack")) {
                JsonElement itemStackJson = jsonObject.get("itemStack");
                int dataVersion = jsonObject.has("itemStackDataVersion")
                        ? jsonObject.get("itemStackDataVersion").getAsInt()
                        : UNVERSIONED_ITEM_STACK_DATA_VERSION;
                int currentDataVersion = currentDataVersion();

                if (dataVersion < currentDataVersion) {
                    try {
                        itemStackJson = DataFixers.getDataFixer()
                                .update(
                                        References.ITEM_STACK,
                                        new Dynamic<>(JsonOps.INSTANCE, itemStackJson),
                                        dataVersion,
                                        currentDataVersion)
                                .getValue();
                        dataVersion = currentDataVersion;
                    } catch (RuntimeException e) {
                        // Keep the original stack and version so it can be recovered later.
                        WynntilsMod.warn("Failed to migrate saved ItemStack from data version " + dataVersion, e);
                    }
                }

                return new SavedItem(base64, categories, itemStackJson, dataVersion, null);
            }

            ItemStackInfo legacyItemStack = context.deserialize(jsonObject.get("itemStackInfo"), ItemStackInfo.class);
            return new SavedItem(base64, categories, null, 0, legacyItemStack);
        }

        @Override
        public JsonElement serialize(SavedItem src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject jsonObject = new JsonObject();

            // Add base64 to jsonObject
            jsonObject.addProperty("base64", src.base64());

            // Add categories to jsonObject
            jsonObject.add("categories", context.serialize(src.categories()));

            if (src.itemStackJson != null) {
                jsonObject.add("itemStack", src.itemStackJson);
                jsonObject.addProperty("itemStackDataVersion", src.itemStackDataVersion);
            } else if (src.legacyItemStack != null) {
                jsonObject.add("itemStackInfo", context.serialize(src.legacyItemStack));
            }

            return jsonObject;
        }
    }

    private record ItemStackInfo(int itemId, int damage, int color) {}
}
