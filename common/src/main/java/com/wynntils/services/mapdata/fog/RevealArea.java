/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import java.util.Collection;

/** Chunks that are discovered together, and the chunk their reveal spreads out from. */
public record RevealArea(long centerChunk, Collection<Long> chunks) {}
