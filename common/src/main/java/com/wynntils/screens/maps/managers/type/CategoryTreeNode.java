/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers.type;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class CategoryTreeNode {
    private final String fullId;
    private final String name;
    private final List<CategoryTreeNode> children = new ArrayList<>();

    public CategoryTreeNode(String fullId, String name, List<CategoryTreeNode> children) {
        this.fullId = fullId;
        this.name = name;
        this.children.addAll(children);
    }

    public CategoryTreeNode(String fullId, String name) {
        this(fullId, name, new ArrayList<>());
    }

    public String getFullId() {
        return fullId;
    }

    public String getName() {
        return name;
    }

    public List<CategoryTreeNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }

    public void addChild(CategoryTreeNode child) {
        children.add(child);
    }

    public CategoryTreeNode getChildByName(String name) {
        for (CategoryTreeNode child : children) {
            if (child.getName().equals(name)) {
                return child;
            }
        }
        return null;
    }

    public void sortChildren(Comparator<CategoryTreeNode> comparator) {
        children.sort(comparator);
    }
}
