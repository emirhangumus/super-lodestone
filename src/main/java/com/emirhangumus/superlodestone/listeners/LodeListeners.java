package com.emirhangumus.superlodestone.listeners;

import com.emirhangumus.superlodestone.SuperLodestonePlugin;
import com.emirhangumus.superlodestone.storage.YamlStorage;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import java.util.UUID;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class LodeListeners implements Listener {

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        ItemStack inHand = e.getItemInHand();
        if (inHand == null) return;
        ItemMeta meta = inHand.getItemMeta();
        if (meta == null) return;
        if (!meta.getPersistentDataContainer().has(SuperLodestonePlugin.KEY_ITEM, PersistentDataType.BYTE)) return;

        Block b = e.getBlockPlaced();
        if (b.getType() != Material.LODESTONE) return;

        Location l = b.getLocation();
        YamlStorage store = SuperLodestonePlugin.get().storage();
        String id = store.idFor(l);
        Player player = e.getPlayer();
        
        // Check if a Super Lodestone already exists at this location
        if (store.getLodestones().containsKey(id)) {
            player.sendMessage(ChatColor.RED + "A Super Lodestone already exists at this location!");
            e.setCancelled(true);
            return;
        }
        
        store.getLodestones().put(id, l);
        store.setLodestoneOwner(id, player.getUniqueId());
        String defaultMode = SuperLodestonePlugin.get().getConfig().getString("default-access-mode", "private");
        store.setLodestoneAccessMode(id, defaultMode);
        store.setLodestoneTimestamp(id, System.currentTimeMillis());

        player.sendMessage(ChatColor.GOLD + "Placed a Super Lodestone! " + ChatColor.GRAY + "Sneak-right-click to bind, right-click to manage.");
        player.sendMessage(ChatColor.GRAY + "Access mode: " + ChatColor.YELLOW + defaultMode.toUpperCase());
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (b.getType() != Material.LODESTONE) return;
        YamlStorage store = SuperLodestonePlugin.get().storage();
        String id = store.idFor(b.getLocation());
        
        // Check if this is a Super Lodestone first
        if (!store.getLodestones().containsKey(id)) return; // not a Super Lodestone
        
        Player breaker = e.getPlayer();
        UUID owner = store.getLodestoneOwner(id);
        
        // Only owner can break their own lodestone (unless they have admin permission)
        if (owner != null && !owner.equals(breaker.getUniqueId()) && !breaker.hasPermission("superlodestone.admin")) {
            e.setCancelled(true);
            breaker.sendMessage(ChatColor.RED + "You can only break your own Super Lodestones!");
            return;
        }
        
        // Now it's safe to remove from storage since we know they have permission
        store.getLodestones().remove(id);
        
        // Clean any binds pointing to this id from ALL players
        int removedBinds = 0;
        for (java.util.Map.Entry<java.util.UUID, java.util.List<String>> en : store.getBinds().entrySet()) {
            boolean removed = en.getValue().removeIf(s -> s.equals(id));
            if (removed) removedBinds++;
        }
        
        // Clean any saved names for this id
        for (java.util.Map.Entry<java.util.UUID, java.util.Map<String,String>> en : store.getNames().entrySet()) {
            en.getValue().remove(id);
        }
        
        // Remove ownership and access mode data
        store.getLodestoneOwners().remove(id);
        store.getLodestoneAccessModes().remove(id);
        store.getLodestoneTimestamps().remove(id);
        
        // Remove bind timestamps for this lodestone from all players
        for (java.util.Map<String, Long> playerTimestamps : store.getBindTimestamps().values()) {
            playerTimestamps.remove(id);
        }
        
        // Ensure we drop our tagged item so when re-placing it's recognized as Super
        e.setDropItems(false);
        ItemStack drop = new ItemStack(Material.LODESTONE, 1);
        ItemMeta meta = drop.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "Super Lodestone");
        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(ChatColor.GRAY + "Teleport anchor");
        lore.add(ChatColor.DARK_GRAY + "Sneak-right-click to bind");
        lore.add(ChatColor.DARK_GRAY + "Right-click to view info");
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(SuperLodestonePlugin.KEY_ITEM, PersistentDataType.BYTE, (byte)1);
        drop.setItemMeta(meta);
        b.getWorld().dropItemNaturally(b.getLocation(), drop);

        breaker.sendMessage(ChatColor.RED + "Super Lodestone removed. " + ChatColor.GRAY + "Removed from " + removedBinds + " player(s) bind lists.");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return; // ignore off-hand
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return; // only right-click block
        if (e.getClickedBlock() == null) return;
        if (e.getClickedBlock().getType() != Material.LODESTONE) return;
        YamlStorage store = SuperLodestonePlugin.get().storage();
        String id = store.idFor(e.getClickedBlock().getLocation());
        if (!store.getLodestones().containsKey(id)) return; // normal lodestone
        
        Player p = e.getPlayer();
        UUID owner = store.getLodestoneOwner(id);
        String accessMode = store.getLodestoneAccessMode(id);
        boolean isOwner = owner != null && owner.equals(p.getUniqueId());
        
        if (p.isSneaking()) {
            // Check max binds limit
            int maxBinds = SuperLodestonePlugin.get().getConfig().getInt("max-binds", 8);
            java.util.List<String> list = store.getBinds().computeIfAbsent(p.getUniqueId(), k -> new java.util.ArrayList<>());
            
            if (!list.contains(id)) {
                // Check access permissions for non-owners
                if (!isOwner && "private".equals(accessMode) && !p.hasPermission("superlodestone.admin")) {
                    p.sendMessage(ChatColor.RED + "This Super Lodestone is private!");
                    e.setCancelled(true);
                    return;
                }
                
                if (list.size() >= maxBinds && !p.hasPermission("superlodestone.admin")) {
                    p.sendMessage(ChatColor.RED + "You can only bind to " + maxBinds + " Super Lodestones! Use /sl unbind to remove some.");
                    e.setCancelled(true);
                    return;
                }
                
                list.add(id);
                store.setBindTimestamp(p.getUniqueId(), id, System.currentTimeMillis());
                String ownerName = "Unknown";
                if (owner != null) {
                    String playerName = org.bukkit.Bukkit.getOfflinePlayer(owner).getName();
                    ownerName = (playerName != null) ? playerName : "Unknown Player";
                }
                p.sendMessage(ChatColor.GREEN + "Added bind: " + ChatColor.YELLOW + id);
                p.sendMessage(ChatColor.GRAY + "Owner: " + ChatColor.AQUA + ownerName + ChatColor.GRAY + " | Access: " + ChatColor.YELLOW + accessMode.toUpperCase());
            } else {
                p.sendMessage(ChatColor.YELLOW + "You already have this Super Lodestone bound!");
            }
            e.setCancelled(true);
        } else {
            // Show info about the lodestone
            String ownerName = "Unknown";
            if (owner != null) {
                String playerName = org.bukkit.Bukkit.getOfflinePlayer(owner).getName();
                ownerName = (playerName != null) ? playerName : "Unknown Player";
            }
            p.sendMessage(ChatColor.GOLD + "=== Super Lodestone Info ===");
            p.sendMessage(ChatColor.GRAY + "ID: " + ChatColor.YELLOW + id);
            p.sendMessage(ChatColor.GRAY + "Owner: " + ChatColor.AQUA + ownerName);
            p.sendMessage(ChatColor.GRAY + "Access: " + ChatColor.YELLOW + accessMode.toUpperCase());
            
            if (isOwner || p.hasPermission("superlodestone.admin")) {
                p.sendMessage(ChatColor.GREEN + "You can manage this lodestone with /sl manage");
            }
            p.sendMessage(ChatColor.GRAY + "Sneak-right-click to bind to your list.");
        }
    }
}
