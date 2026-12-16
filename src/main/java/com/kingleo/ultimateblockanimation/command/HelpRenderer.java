package com.kingleo.ultimateblockanimation.command;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean, dynamic, permission-aware, paginated Adventure help menu styled with Small Caps.
 */
public final class HelpRenderer {

    private record HelpEntry(String syntax, String description, String example, String permission,
                             String clickCommand, boolean runOnClick) {
    }

    private static final List<HelpEntry> PAGE_BASICS = List.of(
            new HelpEntry("/uba menu", "Open the main animations browser GUI", "/uba menu", "uba.menu", "/uba menu", true),
            new HelpEntry("/uba gui [name]", "Open the full editor GUI for an animation", "/uba gui gate", "uba.gui", "/uba gui ", false),
            new HelpEntry("/uba wand", "Receive the Region Selection Wand", "/uba wand", "uba.edit", "/uba wand", true),
            new HelpEntry("/uba pos1 | pos2 | deselect", "Set or clear your Pos1 & Pos2 region", "/uba pos1", "uba.edit", "/uba pos1", false),
            new HelpEntry("/uba create <name>", "Create an animation, enter editor & open GUI", "/uba create gate", "uba.edit", "/uba create ", false),
            new HelpEntry("/uba edit <name> | /uba exit", "Enter or leave 1-slot Editor Mode", "/uba exit", "uba.edit", "/uba edit ", false),
            new HelpEntry("/uba presets", "Open the Particle Presets Studio GUI", "/uba presets", "uba.edit", "/uba presets", true)
    );

    private static final List<HelpEntry> PAGE_FRAMES = List.of(
            new HelpEntry("/uba frame add <name>", "Capture current region as a new frame", "/uba frame add gate", "uba.edit", "/uba frame add ", false),
            new HelpEntry("/uba frame save <name> <#>", "Overwrite an existing frame from world", "/uba frame save gate 1", "uba.edit", "/uba frame save ", false),
            new HelpEntry("/uba frame load <name> <#>", "Load a frame into the world for editing", "/uba frame load gate 1", "uba.edit", "/uba frame load ", false),
            new HelpEntry("/uba frame gui <name> <#>", "Open the single-frame editor GUI", "/uba frame gui gate 1", "uba.edit", "/uba frame gui ", false),
            new HelpEntry("/uba frame delay <name> <#> <ticks>", "Set custom tick duration (-1 = default)", "/uba frame delay gate 1 10", "uba.edit", "/uba frame delay ", false),
            new HelpEntry("/uba frame condition <name> <#> ...", "Set Skip or Jump rules on a frame", "/uba frame condition gate 2 skip night", "uba.edit", "/uba frame condition ", false),
            new HelpEntry("/uba frame insert|duplicate|move|delete", "Insert, copy, reorder, or delete frames", "/uba frame duplicate gate 1", "uba.edit", "/uba frame ", false)
    );

    private static final List<HelpEntry> PAGE_PLAYBACK = List.of(
            new HelpEntry("/uba play <name> [mode]", "Start playback (once, loop, pingpong)", "/uba play gate loop", "uba.play", "/uba play ", false),
            new HelpEntry("/uba pause | resume <name>", "Pause or resume an active animation", "/uba pause gate", "uba.play", "/uba pause ", false),
            new HelpEntry("/uba rewind | stop <name>", "Rewind to Frame #1 or stop playback", "/uba rewind gate", "uba.play", "/uba stop ", false),
            new HelpEntry("/uba set <name> <key> <value>", "Edit settings & all 11 play conditions", "/uba set gate time night", "uba.edit", "/uba set ", false),
            new HelpEntry("/uba list | /uba info <name>", "List animations or inspect full details", "/uba list", "uba.menu", "/uba list", true),
            new HelpEntry("/uba export <name> | /uba import [file]", "Export or import shareable .ubapack bundles", "/uba export gate", "uba.edit", "/uba import", true),
            new HelpEntry("/uba delete <name> | /uba reload", "Delete an animation or reload configs", "/uba reload", "uba.reload", "/uba reload", false)
    );

    private final UltimateBlockAnimation plugin;

    public HelpRenderer(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
    }

    public void sendHelp(CommandSender sender, String pageArg) {
        int page = resolvePage(pageArg);
        String pageTitle = switch (page) {
            case 2 -> "ꜰʀᴀᴍᴇ ᴇᴅɪᴛɪɴɢ";
            case 3 -> "ᴘʟᴀʏʙᴀᴄᴋ & sᴇᴛᴛɪɴɢs";
            default -> "ʙᴀsɪᴄs & ɢᴜɪs";
        };
        List<HelpEntry> rawEntries = switch (page) {
            case 2 -> PAGE_FRAMES;
            case 3 -> PAGE_PLAYBACK;
            default -> PAGE_BASICS;
        };

        List<HelpEntry> visible = new ArrayList<>();
        for (HelpEntry entry : rawEntries) {
            if (sender.hasPermission("uba.admin") || sender.hasPermission(entry.permission())) {
                visible.add(entry);
            }
        }

        String version = plugin.getPluginMeta().getVersion();
        int animCount = plugin.getAnimationManager().getAllAnimations().size();

        // Top spacing + clean gradient header
        sender.sendMessage(Component.empty());
        sender.sendMessage(ColorUtil.colorize(
                "&#C84BFF&lᴜ&#B257F8&lʟ&#9B5DE5&lᴛ&#836AEF&lɪ&#6B78F5&lᴍ&#5385FA&lᴀ&#3B93FD&lᴛ&#23A1FF&lᴇ&#00B4FF&lʙʟᴏᴄᴋᴀɴɪᴍᴀᴛɪᴏɴ"
                        + " &8• &7v" + version + " &8• &f" + pageTitle));

        // Dynamic live status bar for players
        if (sender instanceof Player player) {
            EditorManager.EditorSession session = plugin.getEditorManager().getSession(player.getUniqueId());
            Component status = ColorUtil.colorize("&7" + SmallCapsUtil.toSmallCaps("animations") + ": &b" + animCount);
            if (session != null) {
                Component exitBtn = ColorUtil.colorize(" &8| &d" + SmallCapsUtil.toSmallCaps("editing")
                                + ": &f" + session.animationName + " ")
                        .append(ColorUtil.colorize("&c[" + SmallCapsUtil.toSmallCaps("exit") + "]")
                                .clickEvent(ClickEvent.runCommand("/uba exit"))
                                .hoverEvent(HoverEvent.showText(ColorUtil.colorize("&c" + SmallCapsUtil.toSmallCaps("click to exit editor mode")))));
                status = status.append(exitBtn);
            } else if (player.hasPermission("uba.menu") || player.hasPermission("uba.admin")) {
                Component menuBtn = ColorUtil.colorize(" &8| ")
                        .append(ColorUtil.colorize("&#00B4FF[" + SmallCapsUtil.toSmallCaps("open menu") + "]")
                                .clickEvent(ClickEvent.runCommand("/uba menu"))
                                .hoverEvent(HoverEvent.showText(ColorUtil.colorize("&a" + SmallCapsUtil.toSmallCaps("click to open /uba menu")))));
                status = status.append(menuBtn);
            }
            sender.sendMessage(status);
        }

        sender.sendMessage(ColorUtil.colorize("&8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬"));

        if (visible.isEmpty()) {
            sender.sendMessage(ColorUtil.colorize("&7" + SmallCapsUtil.toSmallCaps("no commands available on this page for your permissions.")));
        } else {
            for (HelpEntry entry : visible) {
                Component hover = ColorUtil.colorize(
                        "&#9B5DE5&l" + entry.syntax() + "\n"
                                + "&7" + SmallCapsUtil.toSmallCaps(entry.description()) + "\n\n"
                                + "&8" + SmallCapsUtil.toSmallCaps("example") + ": &f" + entry.example() + "\n"
                                + "&8" + SmallCapsUtil.toSmallCaps("permission") + ": &e" + entry.permission() + "\n"
                                + (entry.runOnClick()
                                        ? "&a▸ " + SmallCapsUtil.toSmallCaps("click to run")
                                        : "&e▸ " + SmallCapsUtil.toSmallCaps("click to suggest")));

                ClickEvent click = entry.runOnClick()
                        ? ClickEvent.runCommand(entry.clickCommand())
                        : ClickEvent.suggestCommand(entry.clickCommand());

                Component line = ColorUtil.colorize(" &8▸ &#00B4FF" + entry.syntax()
                                + " &8- &7" + SmallCapsUtil.toSmallCaps(entry.description()))
                        .hoverEvent(HoverEvent.showText(hover))
                        .clickEvent(click);
                sender.sendMessage(line);
            }
        }

        sender.sendMessage(ColorUtil.colorize("&8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬"));

        // Interactive pagination footer
        Component nav = Component.empty();
        if (page > 1) {
            nav = nav.append(ColorUtil.colorize("&e[« " + SmallCapsUtil.toSmallCaps("prev") + "] ")
                    .clickEvent(ClickEvent.runCommand("/uba help " + (page - 1)))
                    .hoverEvent(HoverEvent.showText(ColorUtil.colorize("&7" + SmallCapsUtil.toSmallCaps("go to page " + (page - 1))))));
        } else {
            nav = nav.append(ColorUtil.colorize("&8[« " + SmallCapsUtil.toSmallCaps("prev") + "] "));
        }

        nav = nav.append(tabButton("1 " + SmallCapsUtil.toSmallCaps("basics"), page == 1, "/uba help 1"))
                .append(ColorUtil.colorize(" "))
                .append(tabButton("2 " + SmallCapsUtil.toSmallCaps("frames"), page == 2, "/uba help 2"))
                .append(ColorUtil.colorize(" "))
                .append(tabButton("3 " + SmallCapsUtil.toSmallCaps("playback"), page == 3, "/uba help 3"));

        if (page < 3) {
            nav = nav.append(ColorUtil.colorize(" &e[" + SmallCapsUtil.toSmallCaps("next") + " »]")
                    .clickEvent(ClickEvent.runCommand("/uba help " + (page + 1)))
                    .hoverEvent(HoverEvent.showText(ColorUtil.colorize("&7" + SmallCapsUtil.toSmallCaps("go to page " + (page + 1))))));
        } else {
            nav = nav.append(ColorUtil.colorize(" &8[" + SmallCapsUtil.toSmallCaps("next") + " »]"));
        }

        sender.sendMessage(nav);
        sender.sendMessage(Component.empty());
    }

    private Component tabButton(String label, boolean active, String command) {
        if (active) {
            return ColorUtil.colorize("&#C84BFF&l[" + label + "]");
        }
        return ColorUtil.colorize("&7[" + label + "]")
                .clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(ColorUtil.colorize("&e" + SmallCapsUtil.toSmallCaps("click to view " + label))));
    }

    private int resolvePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 1;
        }
        String lower = raw.trim().toLowerCase();
        return switch (lower) {
            case "2", "frame", "frames" -> 2;
            case "3", "play", "playback", "settings", "conditions" -> 3;
            default -> 1;
        };
    }
}
