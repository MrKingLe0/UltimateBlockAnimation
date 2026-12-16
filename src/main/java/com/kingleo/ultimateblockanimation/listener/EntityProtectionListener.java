package com.kingleo.ultimateblockanimation.listener;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.gui.EntityEditorGui;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Protects animated/frozen entities from being targeted or damaged by other mobs/projectiles,
 * allows operators in Editor Mode to 1-hit insta-remove any entity inside their active region,
 * and opens the live Entity Property Editor GUI when right-clicking any entity inside the active region.
 */
public final class EntityProtectionListener implements Listener {

    private final UltimateBlockAnimation plugin;
    private final Map<UUID, Integer> lastEntityEditTick = new HashMap<>();

    public EntityProtectionListener(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastEntityEditTick.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobTarget(EntityTargetLivingEntityEvent event) {
        Entity target = event.getTarget();
        if (target == null || target instanceof Player) {
            return;
        }
        if (plugin.getAnimationManager().isProtectedAnimationEntity(target)) {
            event.setCancelled(true);
            event.setTarget(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityRightClick(PlayerInteractEntityEvent event) {
        handleEntityInteract(event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorStandRightClick(PlayerInteractAtEntityEvent event) {
        handleEntityInteract(event);
    }

    /**
     * Marker ArmorStands (hitbox off) have a 0x0x0 client bounding box, so Minecraft never fires
     * PlayerInteractAtEntityEvent on them. In Editor Mode, raytrace their virtual hitbox so admins
     * can still Right-Click to edit or Shift+Left-Click to remove them.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onMarkerArmorStandClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        boolean isRight = (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK);
        boolean isLeft = (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK);
        if (!isRight && !isLeft) {
            return;
        }
        Player player = event.getPlayer();
        if (isLeft && !player.isSneaking()) {
            return;
        }
        if (FrameParticle.isPreviewing(player.getUniqueId())) {
            return;
        }
        EditorManager.EditorSession session = plugin.getEditorManager().getSession(player.getUniqueId());
        if (session == null || (!player.hasPermission("uba.edit") && !player.hasPermission("uba.admin"))) {
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (plugin.getEditorManager().isWand(hand)
                || plugin.getEditorManager().isEditorTool(hand)
                || plugin.getEditorManager().isParticleTool(hand)
                || plugin.getEditorManager().isPresetParticleTool(hand)) {
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(session.animationName);
        if (anim == null || anim.getRegion().getWorld() == null
                || !anim.getRegion().getWorld().equals(player.getWorld())) {
            return;
        }

        ArmorStand marker = findAimedMarkerArmorStand(player, anim, event);
        if (marker == null) {
            return;
        }

        event.setCancelled(true);
        if (isLeft) {
            plugin.getAnimationManager().untrackEntityCollision(marker.getUniqueId());
            marker.getWorld().spawnParticle(Particle.CLOUD, marker.getLocation().add(0, 0.5, 0), 8, 0.2, 0.2, 0.2, 0.02);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.6f, 1.3f);
            marker.remove();
            return;
        }

        int nowTick = Bukkit.getCurrentTick();
        Integer last = lastEntityEditTick.get(player.getUniqueId());
        if (last != null && nowTick - last <= 1) {
            return;
        }
        lastEntityEditTick.put(player.getUniqueId(), nowTick);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        EntityEditorGui.open(plugin, player, anim, marker);
    }

    private ArmorStand findAimedMarkerArmorStand(Player player, BlockAnimation anim, PlayerInteractEvent event) {
        Location eye = player.getEyeLocation();
        Vector eyeVec = eye.toVector();
        Vector dir = eye.getDirection().normalize();
        double maxDist = 5.5;
        if (event.getClickedBlock() != null) {
            double blockDist = eyeVec.distance(event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5).toVector());
            maxDist = Math.min(maxDist, blockDist + 0.65);
        }

        BoundingBox regionBox = anim.getRegion().toBoundingBox().expand(0.5);
        ArmorStand best = null;
        double bestDist = maxDist;

        for (Entity entity : player.getNearbyEntities(6.0, 6.0, 6.0)) {
            if (!(entity instanceof ArmorStand as) || !as.isValid() || !as.isMarker()) {
                continue;
            }
            if (!regionBox.contains(as.getLocation().toVector())) {
                continue;
            }
            double scale = 1.0;
            var scaleAttr = as.getAttribute(org.bukkit.attribute.Attribute.SCALE);
            if (scaleAttr != null) {
                scale = Math.max(0.25, Math.min(4.0, scaleAttr.getValue()));
            }
            double height = (as.isSmall() ? 1.0 : 1.98) * scale;
            double halfW = (as.isSmall() ? 0.30 : 0.42) * scale;
            Location base = as.getLocation();
            BoundingBox virtualBox = new BoundingBox(
                    base.getX() - halfW, base.getY(), base.getZ() - halfW,
                    base.getX() + halfW, base.getY() + height, base.getZ() + halfW
            );
            RayTraceResult hit = virtualBox.rayTrace(eyeVec, dir, bestDist);
            if (hit != null) {
                double dist = hit.getHitPosition().distance(eyeVec);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = as;
                }
            }
        }
        return best;
    }

    private void handleEntityInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Entity target = event.getRightClicked();
        if (!plugin.getAnimationManager().isCapturableOrFreezableEntity(target)) {
            return;
        }
        Player player = event.getPlayer();
        if (FrameParticle.isPreviewing(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        EditorManager.EditorSession session = plugin.getEditorManager().getSession(player.getUniqueId());
        if (session == null || (!player.hasPermission("uba.edit") && !player.hasPermission("uba.admin"))) {
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (plugin.getEditorManager().isWand(hand)
                || plugin.getEditorManager().isEditorTool(hand)
                || plugin.getEditorManager().isParticleTool(hand)
                || plugin.getEditorManager().isPresetParticleTool(hand)) {
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(session.animationName);
        if (anim == null || anim.getRegion().getWorld() == null
                || !anim.getRegion().getWorld().equals(target.getWorld())
                || !anim.getRegion().toBoundingBox().expand(0.5).contains(target.getLocation().toVector())) {
            return;
        }

        event.setCancelled(true);
        int nowTick = Bukkit.getCurrentTick();
        Integer last = lastEntityEditTick.get(player.getUniqueId());
        if (last != null && nowTick - last <= 1) {
            return;
        }
        lastEntityEditTick.put(player.getUniqueId(), nowTick);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        EntityEditorGui.open(plugin, player, anim, target);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Entity victim = event.getEntity();
        if (!plugin.getAnimationManager().isCapturableOrFreezableEntity(victim)) {
            return;
        }

        // 1. Operator in Editor Mode: 1-hit insta-remove any non-player entity inside their active region
        if (event.getDamager() instanceof Player player) {
            if (FrameParticle.isPreviewing(player.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (plugin.getEditorManager().isParticleTool(hand)
                    || plugin.getEditorManager().isPresetParticleTool(hand)) {
                event.setCancelled(true);
                return;
            }
            EditorManager.EditorSession session = plugin.getEditorManager().getSession(player.getUniqueId());
            if (session != null && (player.hasPermission("uba.edit") || player.hasPermission("uba.admin"))) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(session.animationName);
                if (anim != null
                        && anim.getRegion().getWorld() != null
                        && anim.getRegion().getWorld().equals(victim.getWorld())
                        && anim.getRegion().toBoundingBox().expand(0.5).contains(victim.getLocation().toVector())) {
                    event.setCancelled(true);
                    if (!player.isSneaking()) {
                        plugin.getMessageManager().send(player, "entity.shift-left-remove-hint");
                        return;
                    }
                    plugin.getAnimationManager().untrackEntityCollision(victim.getUniqueId());
                    victim.getWorld().spawnParticle(Particle.CLOUD, victim.getLocation().add(0, 0.5, 0), 8, 0.2, 0.2, 0.2, 0.02);
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.6f, 1.3f);
                    victim.remove();
                    return;
                }
            }
            return;
        }

        // 2. Non-player attacker (mob or mob-shot projectile) hitting a protected/frozen animation entity
        if (plugin.getAnimationManager().isProtectedAnimationEntity(victim)) {
            if (event.getDamager() instanceof Projectile proj) {
                if (proj.getShooter() instanceof Player) {
                    return;
                }
                proj.remove();
            }
            event.setCancelled(true);
        }
    }
}
