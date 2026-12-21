/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.persisted.upfixers.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.core.persisted.PersistedValue;
import com.wynntils.core.persisted.upfixers.Upfixer;
import com.wynntils.models.territories.TerritoryModel;
import com.wynntils.utils.EnumUtils;
import java.util.Set;

public class TerritoryLookupApiInfoToTerritorySourceUpfixer implements Upfixer {
    private static final String LOOKUP_KEY = "territoryModel.lookupApiInfo";
    private static final String SOURCE_KEY = "territoryModel.territorySource";

    @Override
    public boolean apply(JsonObject configObject, Set<PersistedValue<?>> persisteds) {
        JsonElement lookupApiInfo = configObject.remove(LOOKUP_KEY);
        if (lookupApiInfo != null && !configObject.has(SOURCE_KEY)) {
            boolean lookup = lookupApiInfo.getAsBoolean();
            configObject.addProperty(
                    SOURCE_KEY,
                    EnumUtils.toJsonFormat(
                            lookup ? TerritoryModel.TerritorySource.API : TerritoryModel.TerritorySource.ADVANCEMENT));
        }

        return true;
    }
}
