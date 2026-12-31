/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.items.items.gui;

import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.items.properties.CountedItemProperty;
import com.wynntils.utils.colors.CustomColor;

public class SkillPointItem extends GuiItem implements CountedItemProperty {
    private final Skill skill;
    private final int skillPoints;
    private final int gearSkillPoints;

    public SkillPointItem(Skill skill, int skillPoints, int gearSkillPoints) {
        this.skill = skill;
        this.skillPoints = skillPoints;
        this.gearSkillPoints = gearSkillPoints;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getSkillPoints() {
        return skillPoints;
    }

    public int getGearSkillPoints() {
        return gearSkillPoints;
    }

    public int getAssignedAmount() {
        return skillPoints - gearSkillPoints;
    }

    @Override
    public int getCount() {
        return skillPoints;
    }

    @Override
    public CustomColor getCountColor() {
        return CustomColor.fromTextColor(skill.getTextColor());
    }

    @Override
    public String toString() {
        return "SkillPointItem{" + "skill=" + skill + ", skillPoints=" + skillPoints + ", gearSkillPoints="
                + gearSkillPoints + '}';
    }
}
