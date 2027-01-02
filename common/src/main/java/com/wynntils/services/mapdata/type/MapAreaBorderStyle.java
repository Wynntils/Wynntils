/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.type;

public enum MapAreaBorderStyle {
    // A single prism, outlining the area from the bottom to the top of the world
    BOX,
    // Evenly spaced outlines of the area, stacked around the camera's height
    LAYERS
}
