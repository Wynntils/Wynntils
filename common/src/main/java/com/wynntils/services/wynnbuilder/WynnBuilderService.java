/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.gson.JsonArray;
import com.wynntils.core.components.Service;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.net.UrlId;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WynnBuilderService extends Service {
    private static final Pattern LINK_PATTERN = Pattern.compile(
            "^(?:https?://)?(?:wynnbuilder(?:-beta)?|hppeng-wynn)\\.github\\.io/(?:builder/?)?(?:index\\.html)?"
                    + "(?:\\?[^#]*)?#(?<hash>[\\w+-]+)(?=\\s|$)");

    // The index is the version number used in links, see
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/load_item.js#L208
    private JsonArray versions = new JsonArray();

    public WynnBuilderService() {
        super(List.of());
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        registry.registerDownload(UrlId.DATA_STATIC_WYNNBUILDER).handleJsonArray(this::handleVersions);
    }

    static Optional<String> getHash(String link) {
        Matcher matcher = LINK_PATTERN.matcher(link.trim());
        return matcher.lookingAt() ? Optional.of(matcher.group("hash")) : Optional.empty();
    }

    private void handleVersions(JsonArray json) {
        versions = json;
    }
}
