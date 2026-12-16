package com.kingleo.ultimateblockanimation.listener;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.gui.AnimationEditGui;
import com.kingleo.ultimateblockanimation.gui.ParticleEditGui;
import com.kingleo.ultimateblockanimation.gui.ParticleListGui;
import com.kingleo.ultimateblockanimation.gui.ParticlePresetGui;
import com.kingleo.ultimateblockanimation.manager.ParticlePresetManager;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Handles Region Wand selection clicks and the single non-intrusive Editor Mode hotbar tool.
 */
public final class EditorToolListener implements Listener {

    private final UltimateBlockAnimation plugin;

    public EditorToolListener(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }

        EditorManager editorManager = plugin.getEditorManager();
        String toolId = editorManager.getToolId(item);
        if (toolId == null) {
            return;
        }

        Player player = event.getPlayer();
        if (FrameParticle.isPreviewing(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (plugin.getPlacementManager().isPlacing(player.getUniqueId())) {
            event.setCancelled(true);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            plugin.getMessageManager().send(player, "placement.blocked-tool");
            return;
        }
        Action action = event.getAction();

        // 1. Region Selection Wand
        if (EditorManager.TOOL_WAND.equals(toolId)) {
            if (!player.hasPermission("uba.edit") && !player.hasPermission("uba.admin")) {
                plugin.getMessageManager().send(player, "general.no-permission");
                return;
            }
            Block clicked = event.getClickedBlock();
            if (clicked == null) {
                return;
            }
            event.setCancelled(true);
            Location loc = clicked.getLocation();
            if (action == Action.LEFT_CLICK_BLOCK) {
                plugin.getAnimationManager().setPos1(player.getUniqueId(), loc);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f);
                plugin.getMessageManager().send(player, "selection.pos1-set",
                        "%x%", String.valueOf(loc.getBlockX()),
                        "%y%", String.valueOf(loc.getBlockY()),
                        "%z%", String.valueOf(loc.getBlockZ()),
                        "%world%", loc.getWorld().getName());
            } else if (action == Action.RIGHT_CLICK_BLOCK) {
                plugin.getAnimationManager().setPos2(player.getUniqueId(), loc);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.5f);
                plugin.getMessageManager().send(player, "selection.pos2-set",
                        "%x%", String.valueOf(loc.getBlockX()),
                        "%y%", String.valueOf(loc.getBlockY()),
                        "%z%", String.valueOf(loc.getBlockZ()),
                        "%world%", loc.getWorld().getName());
            }
            return;
        }

        // 2. Particle Editor Tool
        if (EditorManager.TOOL_PARTICLE.equals(toolId)) {
            event.setCancelled(true);
            EditorManager.EditorSession pSession = editorManager.getSession(player.getUniqueId());
            if (pSession == null) {
                player.getInventory().setItemInMainHand(null);
                return;
            }
            BlockAnimation pAnim = plugin.getAnimationManager().getAnimation(pSession.animationName);
            if (pAnim == null) {
                editorManager.exitEditor(player, false);
                return;
            }
            if (pAnim.getFrameCount() == 0) {
                plugin.getMessageManager().send(player, "animation.no-frames", "%name%", pAnim.getName());
                return;
            }
            int fIdx = Math.max(0, Math.min(pSession.currentFrameIndex, pAnim.getFrameCount() - 1));
            AnimationFrame activeFrame = pAnim.getFrame(fIdx);
            if (activeFrame == null) return;

            if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
                Location placeLoc = (action == Action.LEFT_CLICK_BLOCK && event.getClickedBlock() != null)
                        ? event.getClickedBlock().getLocation().add(0.5, 1.1, 0.5)
                        : player.getLocation().clone().add(0, 1.0, 0);
                FrameParticle fp = new FrameParticle(0, 0, 0);
                fp.setFromWorldLocation(pAnim.getRegion(), placeLoc);
                activeFrame.addParticle(fp);
                plugin.getAnimationManager().save(pAnim);
                int newIdx = activeFrame.getParticles().size() - 1;
                pSession.lastParticleIndex = newIdx;
                fp.spawnAt(placeLoc);
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                plugin.getMessageManager().send(player, "particle.placed",
                        "%index%", String.valueOf(newIdx + 1),
                        "%frame%", String.valueOf(fIdx + 1));
            } else if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                if (player.isSneaking() || activeFrame.getParticles().isEmpty()) {
                    ParticleListGui.open(plugin, player, pAnim, fIdx, 0, true);
                } else {
                    int targetPIdx = (pSession.lastParticleIndex >= 0 && pSession.lastParticleIndex < activeFrame.getParticles().size())
                            ? pSession.lastParticleIndex
                            : activeFrame.getParticles().size() - 1;
                    ParticleEditGui.open(plugin, player, pAnim, fIdx, targetPIdx, true);
                }
            }
            return;
        }

        // 2b. Standalone Preset Particle Tool (Place Forever / Edit Nearest / Drop to Remove)
        if (EditorManager.TOOL_PRESET_PARTICLE.equals(toolId)) {
            event.setCancelled(true);
            if (!player.hasPermission("uba.edit") && !player.hasPermission("uba.admin")) {
                plugin.getMessageManager().send(player, "general.no-permission");
                return;
            }
            ParticlePresetManager pm = plugin.getParticlePresetManager();

            if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
                if (player.isSneaking()) {
                    ParticlePresetManager.WorldPresetEffect nearest = pm.findNearestWorldEffect(player.getLocation(), 10.0);
                    if (nearest == null) {
                        plugin.getMessageManager().send(player, "particle.preset-none-nearby");
                        return;
                    }
                    pm.removeWorldEffect(nearest.getId());
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    plugin.getMessageManager().send(player, "particle.preset-world-removed", "%name%", nearest.getPresetName());
                    return;
                }
                String bound = editorManager.getBoundPresetName(item);
                if (bound == null || !pm.exists(bound)) {
                    java.util.List<String> names = pm.getPresetNames();
                    if (names.isEmpty()) {
                        plugin.getMessageManager().send(player, "particle.preset-none-created");
                        ParticlePresetGui.openStandalone(plugin, player, 0);
                        return;
                    }
                    bound = names.get(0);
                }
                Location placeLoc = (action == Action.LEFT_CLICK_BLOCK && event.getClickedBlock() != null)
                        ? event.getClickedBlock().getLocation().add(0.5, 1.1, 0.5)
                        : player.getLocation().clone().add(0, 1.0, 0);
                ParticlePresetManager.WorldPresetEffect placed = pm.placeWorldEffect(bound, placeLoc);
                if (placed != null) {
                    FrameParticle fp = pm.getPreset(placed.getPresetName());
                    if (fp != null) {
                        fp.spawnAt(placeLoc);
                    }
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                    plugin.getMessageManager().send(player, "particle.preset-placed-forever",
                            "%name%", placed.getPresetName(),
                            "%coords%", placed.formatCoords());
                }
                return;
            }

            if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                if (player.isSneaking()) {
                    ParticlePresetGui.openStandalone(plugin, player, 0);
                    return;
                }
                ParticlePresetManager.WorldPresetEffect nearest = pm.findNearestWorldEffect(player.getLocation(), 24.0);
                if (nearest != null && pm.exists(nearest.getPresetName())) {
                    ParticleEditGui.openPlacedPreset(plugin, player, nearest.getPresetName(), nearest.getId());
                } else {
                    plugin.getMessageManager().send(player, "particle.preset-none-nearby");
                    ParticlePresetGui.openStandalone(plugin, player, 0);
                }
                return;
            }
            return;
        }

        // 3. Single Editor Opener Tool (Slot 9)
        if (!EditorManager.TOOL_EDITOR_OPENER.equals(toolId)) {
            return;
        }

        event.setCancelled(true);

        EditorManager.EditorSession session = editorManager.getSession(player.getUniqueId());
        if (session == null) {
            player.getInventory().setItemInMainHand(null);
            return;
        }
        BlockAnimation animation = plugin.getAnimationManager().getAnimation(session.animationName);
        if (animation == null) {
            editorManager.exitEditor(player, false);
            return;
        }

        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            if (player.isSneaking()) {
                quickSaveFrame(player, animation, session);
            } else {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                AnimationEditGui.open(plugin, player, animation);
            }
        } else if (action == Action.LEFT_CLICK_AIR) {
            if (animation.getFrameCount() == 0) {
                plugin.getMessageManager().send(player, "animation.no-frames", "%name%", animation.getName());
                return;
            }
            int delta = player.isSneaking() ? -1 : 1;
            session.currentFrameIndex = (session.currentFrameIndex + delta + animation.getFrameCount()) % animation.getFrameCount();
            plugin.getPlaybackManager().stop(animation.getName());
            AnimationFrame frame = animation.getFrame(session.currentFrameIndex);
            if (frame != null) {
                plugin.getAnimationManager().applyFrameReal(animation, frame, null);
                editorManager.refreshEditorItem(player, animation, session);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, delta > 0 ? 1.3f : 0.9f);
                plugin.getMessageManager().send(player, "frame.loaded",
                        "%index%", String.valueOf(session.currentFrameIndex + 1),
                        "%name%", animation.getName());
            }
        }
    }

    private void quickSaveFrame(Player player, BlockAnimation animation, EditorManager.EditorSession session) {
        if (animation.getFrameCount() == 0) {
            AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, -1);
            if (captured != null) {
                animation.addFrame(captured);
                session.currentFrameIndex = 0;
                plugin.getAnimationManager().save(animation);
                plugin.getEditorManager().refreshEditorItem(player, animation, session);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                plugin.getMessageManager().send(player, "frame.added",
                        "%index%", "1",
                        "%name%", animation.getName(),
                        "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                        "%entities%", String.valueOf(captured.getEntities().size()));
            }
        } else {
            session.currentFrameIndex = Math.max(0, Math.min(session.currentFrameIndex, animation.getFrameCount() - 1));
            AnimationFrame existing = animation.getFrame(session.currentFrameIndex);
            int delay = existing != null ? existing.getDelayTicks() : -1;
            AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, delay);
            if (captured != null) {
                if (existing != null) {
                    captured.copyMetaFrom(existing);
                }
                animation.setFrame(session.currentFrameIndex, captured);
                plugin.getAnimationManager().save(animation);
                plugin.getEditorManager().refreshEditorItem(player, animation, session);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.6f);
                plugin.getMessageManager().send(player, "frame.saved",
                        "%index%", String.valueOf(session.currentFrameIndex + 1),
                        "%name%", animation.getName(),
                        "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                        "%entities%", String.valueOf(captured.getEntities().size()));
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack dropped = event.getItemDrop().getItemStack();
        EditorManager em = plugin.getEditorManager();
        if (em.isWand(dropped)) {
            event.getItemDrop().remove();
            Player p = event.getPlayer();
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.5f, 0.6f);
            plugin.getMessageManager().send(p, "selection.wand-removed");
            return;
        }
        if (em.isPresetParticleTool(dropped)) {
            event.getItemDrop().remove();
            Player p = event.getPlayer();
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.5f, 0.6f);
            plugin.getMessageManager().send(p, "particle.preset-tool-removed");
            return;
        }
        if (em.isEditorTool(dropped) || em.isParticleTool(dropped)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        EditorManager em = plugin.getEditorManager();
        event.getDrops().removeIf(item -> em.isWand(item) || em.isEditorTool(item) || em.isParticleTool(item) || em.isPresetParticleTool(item));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (plugin.getPlacementManager().isPlacing(event.getPlayer().getUniqueId())) {
            plugin.getPlacementManager().cancelPlacement(event.getPlayer(), false);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        FrameParticle.clearPreview(event.getPlayer().getUniqueId());
        plugin.getPlacementManager().cancelPlacement(event.getPlayer(), true);
        plugin.getEditorManager().exitEditor(event.getPlayer(), true);
        plugin.getEditorManager().clearPlayerPrefs(event.getPlayer().getUniqueId());
        plugin.getAnimationManager().clearSelection(event.getPlayer().getUniqueId());
    }
}
