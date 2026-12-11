/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades.event;

import com.wynntils.services.hades.HadesClientHandler;
import net.neoforged.bus.api.Event;

public abstract class HadesEvent extends Event {
    public static class Authenticated extends HadesEvent {}

    public static class Disconnected extends HadesEvent {
        private final HadesClientHandler handler;
        private final boolean unexpected;

        public Disconnected(HadesClientHandler handler, boolean unexpected) {
            this.handler = handler;
            this.unexpected = unexpected;
        }

        public HadesClientHandler getHandler() {
            return handler;
        }

        public boolean isUnexpected() {
            return unexpected;
        }
    }
}
