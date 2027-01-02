/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.gson.JsonArray;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Service;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.net.UrlId;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.wynnbuilder.type.WynnBuilderBuild;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemField;
import com.wynntils.services.wynnbuilder.type.WynnBuilderResult;
import com.wynntils.utils.type.ErrorOr;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.resources.language.I18n;

public final class WynnBuilderService extends Service {
    public static final Pattern LINK_PATTERN = Pattern.compile(
            "^(?:https?://)?(?:wynnbuilder(?:-beta)?|hppeng-wynn)\\.github\\.io/(?:builder/?)?(?:index\\.html)?"
                    + "(?:\\?[^#]*)?#(?<hash>[\\w+-]+)(?=\\s|$)");

    // The index is the version number used in links, see
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/load_item.js#L208
    private JsonArray versions = new JsonArray();
    private List<WynnBuilderCustomItemField> customItemFields = List.of();

    public WynnBuilderService() {
        super(List.of());
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        registry.registerDownload(UrlId.DATA_STATIC_WYNNBUILDER).handleJsonArray(this::handleVersions);
        registry.registerDownload(UrlId.DATA_STATIC_WYNNBUILDER_CUSTOM_ITEM_FIELDS)
                .handleJsonArray(this::handleCustomItemFields);
    }

    public boolean hasData() {
        return !versions.isEmpty() && !customItemFields.isEmpty();
    }

    public ErrorOr<WynnBuilderResult<Loadout>> decodeLoadout(String link, String name) {
        Optional<String> hash = getHash(link);
        if (hash.isEmpty()) return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.notALink"));
        if (!WynnBuilderCodec.isBinaryFormat(hash.get())) {
            return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.outdatedLink"));
        }
        if (!hasData()) return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.dataNotAvailable"));

        try {
            int version = WynnBuilderCodec.decodeVersion(hash.get());
            if (version >= versions.size()) {
                return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.newerVersion"));
            }

            WynnBuilderData data = WynnBuilderData.fromJson(versions, version);
            WynnBuilderBuild build = WynnBuilderCodec.decode(hash.get(), data.getConstants(), customItemFields);

            return ErrorOr.of(WynnBuilderConverter.toLoadout(name, build, data));
        } catch (RuntimeException e) {
            WynntilsMod.warn("Failed to import WynnBuilder link", e);
            return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.importFailed"));
        }
    }

    public ErrorOr<WynnBuilderResult<URI>> encodeLoadout(Loadout loadout) {
        if (!hasData()) return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.dataNotAvailable"));

        try {
            WynnBuilderData data = WynnBuilderData.fromJson(versions, versions.size() - 1);
            ErrorOr<WynnBuilderResult<WynnBuilderBuild>> errorOrResult =
                    WynnBuilderConverter.toWynnBuilderBuild(loadout, data);
            if (errorOrResult.hasError()) return ErrorOr.error(errorOrResult.getError());

            WynnBuilderResult<WynnBuilderBuild> result = errorOrResult.getValue();
            String hash = WynnBuilderCodec.encode(result.value(), data.getConstants(), customItemFields);
            URI link = URI.create(Managers.Url.getUrl(UrlId.LINK_WYNNBUILDER) + hash);

            return ErrorOr.of(new WynnBuilderResult<>(link, result.warnings()));
        } catch (RuntimeException e) {
            WynntilsMod.warn("Failed to create WynnBuilder link", e);
            return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.exportFailed"));
        }
    }

    static Optional<String> getHash(String link) {
        Matcher matcher = LINK_PATTERN.matcher(link.trim());
        return matcher.lookingAt() ? Optional.of(matcher.group("hash")) : Optional.empty();
    }

    private void handleVersions(JsonArray json) {
        versions = json;
    }

    private void handleCustomItemFields(JsonArray json) {
        customItemFields = json.asList().stream()
                .map(field -> Managers.Json.GSON.fromJson(field, WynnBuilderCustomItemField.class))
                .toList();
    }
}
