package com.binhanngvn.betterorbitalstrike;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;

final class StrikeClock {
    private record Task(long due, Runnable action) {}
    private static final Map<ServerLevel, List<Task>> queues = new IdentityHashMap<>();

    static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> queues.keySet().removeIf(level -> level.getServer() == server));
        ServerTickEvents.START_SERVER_TICK.register(server -> server.getAllLevels().forEach(level -> {
            var queue = queues.get(level);
            if (queue == null || queue.isEmpty()) return;
            long now = level.getGameTime();
            // Actions can enqueue more work for the same world.
            var ready = new ArrayList<Task>();
            queue.removeIf(task -> task.due <= now && ready.add(task));
            for (Task task : ready) task.action.run();
        }));
    }

    static void after(ServerLevel level, int ticks, Runnable action) {
        queues.computeIfAbsent(level, key -> new ArrayList<>())
                .add(new Task(level.getGameTime() + ticks, action));
    }
}
