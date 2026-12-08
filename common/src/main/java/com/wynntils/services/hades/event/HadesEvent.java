/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades.event;

import net.neoforged.bus.api.Event;

public abstract class HadesEvent extends Event {
    public static class Authenticated extends HadesEvent {}

    public static class Disconnected extends HadesEvent {
        private final boolean unexpected;

        public Disconnected(boolean unexpected) {
            this.unexpected = unexpected;
        }

        public boolean isUnexpected() {
            return unexpected;
        }
    }
}
