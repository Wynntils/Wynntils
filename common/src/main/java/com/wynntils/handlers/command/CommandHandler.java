/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.command;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handler;
import com.wynntils.core.components.Models;
import com.wynntils.mc.event.CommandSentEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.utils.mc.McUtils;
import java.util.LinkedList;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class CommandHandler extends Handler {
    private static final int TICKS_PER_EXECUTE = 7;

    private final Queue<QueuedCommand> commandQueue = new LinkedList<>();
    private int commandQueueTicks = 0;

    @SubscribeEvent
    public void onTick(TickEvent e) {
        if (!Models.WorldState.onWorld()) return;

        commandQueueTicks--;

        if (commandQueueTicks <= 0 && !commandQueue.isEmpty()) {
            QueuedCommand command = commandQueue.remove();
            if (!command.shouldSend().getAsBoolean()) return;

            WynntilsMod.info("Executing queued command: " + command.text());
            McUtils.mc().getConnection().sendCommand(command.text());
            commandQueueTicks = TICKS_PER_EXECUTE;
        }
    }

    // Commands sent outside the queue (typed, clicked in chat, or sent immediately) count towards the
    // server ratelimit too, so queued commands need to wait for them as well
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCommandSent(CommandSentEvent e) {
        commandQueueTicks = TICKS_PER_EXECUTE;
    }

    /**
     * Sends a command to the Wynncraft server. Commands will be sent as soon as possible, respecting the
     * server ratelimit. Queued commands may take up to {@link TICKS_PER_EXECUTE} each to execute.
     * Use this when the mod requires a command to be sent, but it is not directly requested by the user.
     * If a queue is required, executions happen in the order they are queued.
     * All commands automatically log when they are executed.
     * @param command The command to queue. The leading '/' should not be included.
     */
    public void queueCommand(String command) {
        queueCommand(command, () -> true);
    }

    /**
     * Queues a command that should be discarded if it is no longer needed when it can be sent.
     * The supplied condition is evaluated immediately before sending.
     */
    public void queueCommand(String command, BooleanSupplier shouldSend) {
        if (commandQueueTicks <= 0) {
            if (!shouldSend.getAsBoolean()) return;

            WynntilsMod.info("Executing queued command immediately: " + command);
            McUtils.mc().getConnection().sendCommand(command);
            commandQueueTicks = TICKS_PER_EXECUTE;
        } else {
            commandQueue.add(new QueuedCommand(command, shouldSend));
        }
    }

    /**
     * Sends a command to the Wynncraft server immediately, bypassing the queue.
     * Use this method for user initiated commands, or commands that need to be executed immediately.
     * All commands automatically log when they are executed.
     * @param command The command to execute. The leading '/' should not be included.
     */
    public void sendCommandImmediately(String command) {
        WynntilsMod.info("Executing immediate command: " + command);
        McUtils.mc().getConnection().sendCommand(command);
    }

    private record QueuedCommand(String text, BooleanSupplier shouldSend) {}
}
