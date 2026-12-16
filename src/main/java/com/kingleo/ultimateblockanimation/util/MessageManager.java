package com.kingleo.ultimateblockanimation.util;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * Loads, auto-merges missing keys from defaults, and formats localized messages from messages.yml.
 */
public final class MessageManager {

    private final UltimateBlockAnimation plugin;
    private FileConfiguration messages;
    private String prefix;

    public MessageManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
        try (InputStream defStream = plugin.getResource("messages.yml")) {
            if (defStream != null) {
                YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defStream, StandardCharsets.UTF_8)
                );
                messages.setDefaults(defConfig);
                messages.options().copyDefaults(true);
                messages.save(file);
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not merge default messages.yml keys", ex);
        }
        prefix = messages.getString("prefix");
        if (prefix == null) {
            prefix = "&#9B5DE5&lUBA &8» &r";
        }
    }

    public String getRaw(String path) {
        // Use 1-arg getString so Bukkit's defaults are properly consulted when keys are missing
        String value = messages.getString(path);
        return value != null ? value : "&cMissing message: " + path;
    }

    public Component format(String path, String... placeholders) {
        String text = SmallCapsUtil.toSmallCaps(getRaw(path));
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace(placeholders[i], placeholders[i + 1]);
        }
        return ColorUtil.colorize(prefix + text);
    }

    public void send(CommandSender sender, String path, String... placeholders) {
        sender.sendMessage(format(path, placeholders));
    }

    public void sendRaw(CommandSender sender, String rawMessage) {
        sender.sendMessage(ColorUtil.colorize(rawMessage));
    }
}
