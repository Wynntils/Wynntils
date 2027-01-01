/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.gear.type;

import com.wynntils.models.elements.type.Skill;
import java.util.Map;

public record GearInstanceRequirements(
        boolean levelReqMet, boolean classReqMet, Map<Skill, Boolean> skillReqsMet, boolean questReqMet) {
    public boolean meetsAllRequirements() {
        return meetsNonSkillRequirements() && skillReqsMet.values().stream().allMatch(Boolean::booleanValue);
    }

    public boolean meetsNonSkillRequirements() {
        return levelReqMet && classReqMet && questReqMet;
    }
}
