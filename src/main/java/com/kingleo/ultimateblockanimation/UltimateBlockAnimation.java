package com.kingleo.ultimateblockanimation;

import com.kingleo.ultimateblockanimation.command.UbaCommand;
import com.kingleo.ultimateblockanimation.listener.EditorToolListener;
import com.kingleo.ultimateblockanimation.listener.EntityProtectionListener;
import com.kingleo.ultimateblockanimation.listener.GuiListener;
import com.kingleo.ultimateblockanimation.manager.AnimationManager;
import com.kingleo.ultimateblockanimation.manager.ChatInputManager;
import com.kingleo.ultimateblockanimation.manager.CommandExecutionManager;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.manager.ParticlePresetManager;
import com.kingleo.ultimateblockanimation.manager.PlacementManager;
import com.kingleo.ultimateblockanimation.manager.PlaybackManager;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.storage.AnimationStorage;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.MessageManager;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main entrypoint for UltimateBlockAnimation by King_Le0_.
 */
public final class UltimateBlockAnimation extends JavaPlugin {

    private MessageManager messageManager;
    private AnimationStorage animationStorage;
    private AnimationManager animationManager;
    private PlaybackManager playbackManager;
    private EditorManager editorManager;
    private ChatInputManager chatInputManager;
    private CommandExecutionManager commandExecutionManager;
    private ParticlePresetManager particlePresetManager;
    private PlacementManager placementManager;

    @Override
    public void onEnable() {
        long startMs = System.currentTimeMillis();
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        this.messageManager = new MessageManager(this);
        this.animationStorage = new AnimationStorage(this);
        this.animationManager = new AnimationManager(this, animationStorage);
        this.commandExecutionManager = new CommandExecutionManager(this);
        this.playbackManager = new PlaybackManager(this, animationManager);
        this.editorManager = new EditorManager(this);
        this.chatInputManager = new ChatInputManager(this);
        this.particlePresetManager = new ParticlePresetManager(this);
        this.placementManager = new PlacementManager(this);

        this.animationManager.loadAll();

        getServer().getPluginManager().registerEvents(new GuiListener(), this);
        getServer().getPluginManager().registerEvents(new EditorToolListener(this), this);
        getServer().getPluginManager().registerEvents(new EntityProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(chatInputManager, this);

        UbaCommand ubaCommand = new UbaCommand(this);
        PluginCommand command = getCommand("uba");
        if (command != null) {
            command.setExecutor(ubaCommand);
            command.setTabCompleter(ubaCommand);
        }

        this.playbackManager.startAutoPlayAnimations();

        int animCount = animationManager.getAllAnimations().size();
        int totalFrames = 0;
        for (BlockAnimation a : animationManager.getAllAnimations()) {
            totalFrames += a.getFrameCount();
        }
        long elapsed = System.currentTimeMillis() - startMs;

        sendConsoleBanner(
                "&8&m────────────────────────────────────────────────────",
                "  &#9B5DE5&lᴜʟᴛɪᴍᴀᴛᴇ&#8A6CEB&lʙʟᴏᴄᴋ&#797BF1&lᴀɴɪᴍᴀᴛɪᴏɴ  &7v" + getPluginMeta().getVersion(),
                "  &7" + SmallCapsUtil.toSmallCaps("author") + ": &#FFD166King_Le0_ &8| &7"
                        + SmallCapsUtil.toSmallCaps("platform") + ": &b" + Bukkit.getName() + " " + Bukkit.getMinecraftVersion(),
                "  &7" + SmallCapsUtil.toSmallCaps("loaded") + ": &a" + animCount + " " + SmallCapsUtil.toSmallCaps("animations")
                        + " &8(&f" + totalFrames + " " + SmallCapsUtil.toSmallCaps("frames") + "&8)",
                "  &a✔ " + SmallCapsUtil.toSmallCaps("plugin enabled successfully in ") + "&f" + elapsed + "ms!",
                "&8&m────────────────────────────────────────────────────"
        );
    }

    @Override
    public void onDisable() {
        if (editorManager != null) {
            editorManager.shutdown();
        }
        if (playbackManager != null) {
            playbackManager.shutdown();
        }
        if (commandExecutionManager != null) {
            commandExecutionManager.cancelAll();
        }
        if (particlePresetManager != null) {
            particlePresetManager.shutdown();
        }
        if (placementManager != null) {
            placementManager.shutdown();
        }
        FrameParticle.cancelAllTasks();
        FrameParticle.clearAllPreviews();
        if (animationManager != null) {
            animationManager.saveAllSync();
        }
        sendConsoleBanner(
                "&8&m────────────────────────────────────────────────────",
                "  &#9B5DE5&lᴜʟᴛɪᴍᴀᴛᴇ&#8A6CEB&lʙʟᴏᴄᴋ&#797BF1&lᴀɴɪᴍᴀᴛɪᴏɴ  &7v" + getPluginMeta().getVersion(),
                "  &c✖ " + SmallCapsUtil.toSmallCaps("all animations saved & plugin disabled cleanly."),
                "&8&m────────────────────────────────────────────────────"
        );
    }

    public void reloadPlugin() {
        long startMs = System.currentTimeMillis();
        if (placementManager != null) {
            placementManager.cancelAllSilent();
        }
        reloadConfig();
        messageManager.reload();
        particlePresetManager.load();
        long elapsed = System.currentTimeMillis() - startMs;
        sendConsoleBanner(
                "&8&m────────────────────────────────────────────────────",
                "  &#9B5DE5&lᴜʟᴛɪᴍᴀᴛᴇ&#8A6CEB&lʙʟᴏᴄᴋ&#797BF1&lᴀɴɪᴍᴀᴛɪᴏɴ  &7v" + getPluginMeta().getVersion(),
                "  &b↻ " + SmallCapsUtil.toSmallCaps("config & messages reloaded in ") + "&f" + elapsed + "ms!",
                "&8&m────────────────────────────────────────────────────"
        );
    }

    private void sendConsoleBanner(String... lines) {
        for (String line : lines) {
            Bukkit.getConsoleSender().sendMessage(ColorUtil.colorize(line));
        }
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public AnimationManager getAnimationManager() {
        return animationManager;
    }

    public PlaybackManager getPlaybackManager() {
        return playbackManager;
    }

    public EditorManager getEditorManager() {
        return editorManager;
    }

    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    public CommandExecutionManager getCommandExecutionManager() {
        return commandExecutionManager;
    }

    public ParticlePresetManager getParticlePresetManager() {
        return particlePresetManager;
    }

    public PlacementManager getPlacementManager() {
        return placementManager;
    }
}
