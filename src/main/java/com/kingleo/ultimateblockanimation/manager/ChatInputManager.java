package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures single-line player chat input for GUI actions such as creating an animation or entering custom tick delays.
 */
public final class ChatInputManager implements Listener {

    private final UltimateBlockAnimation plugin;
    private final Map<UUID, PendingInput> pendingInputs = new ConcurrentHashMap<>();

    public ChatInputManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
    }

    public void requestInput(Player player, Consumer<String> onInput, Runnable onCancel) {
        pendingInputs.put(player.getUniqueId(), new PendingInput(onInput, onCancel));
    }

    public void cancel(UUID uuid) {
        pendingInputs.remove(uuid);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingInput pending = pendingInputs.remove(player.getUniqueId());
        if (pending == null) {
            return;
        }

        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.equalsIgnoreCase("cancel")) {
                plugin.getMessageManager().send(player, "general.cancelled");
                if (pending.onCancel != null) {
                    pending.onCancel.run();
                }
                return;
            }
            pending.onInput.accept(text);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingInputs.remove(event.getPlayer().getUniqueId());
    }

    private record PendingInput(Consumer<String> onInput, Runnable onCancel) {
    }
}
