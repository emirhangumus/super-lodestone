package com.emirhangumus.superlodestone.commands;

import com.emirhangumus.superlodestone.SuperLodestonePlugin;
import com.emirhangumus.superlodestone.storage.YamlStorage;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class SLCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }
        YamlStorage store = SuperLodestonePlugin.get().storage();

        if (args.length == 0) {
            p.sendMessage(ChatColor.YELLOW + "Super Lodestone commands:");
            p.sendMessage(ChatColor.GRAY + "/" + label + " list" + ChatColor.DARK_GRAY + " — List your bound lodestones");
            p.sendMessage(ChatColor.GRAY + "/" + label + " tp <name|#|id>" + ChatColor.DARK_GRAY + " — Teleport to one");
            p.sendMessage(ChatColor.GRAY + "/" + label + " unbind <name|#|id>" + ChatColor.DARK_GRAY + " — Remove a bind");
            p.sendMessage(ChatColor.GRAY + "/" + label + " name <name|#|id> <New Name|- >" + ChatColor.DARK_GRAY + " — Rename a bind (use - to clear)");
            p.sendMessage(ChatColor.GRAY + "/" + label + " manage" + ChatColor.DARK_GRAY + " — Manage your owned lodestones");
            p.sendMessage(ChatColor.GRAY + "/" + label + " users <lodestone#>" + ChatColor.DARK_GRAY + " — See who bound to your lodestone");
            if (p.hasPermission("superlodestone.admin")) {
                p.sendMessage(ChatColor.GRAY + "/" + label + " admin" + ChatColor.DARK_GRAY + " — Admin commands");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        List<String> list = store.getSortedBinds(p.getUniqueId()); // Use sorted list by timestamp
        Map<String,String> myNames = store.getNames().getOrDefault(p.getUniqueId(), new java.util.HashMap<>());

        switch (sub) {
            case "list" -> {
                if (list.isEmpty()) {
                    p.sendMessage(ChatColor.RED + "You have no Super Lodestone binds yet. Sneak-right-click one to bind.");
                    return true;
                }
                p.sendMessage(ChatColor.YELLOW + "Your Super Lodestones:");
                for (int i = 0; i < list.size(); i++) {
                    String id = list.get(i);
                    String friendly = myNames.get(id);
                    Location l = store.getLodestones().get(id);
                    String status = (l != null && l.getWorld() != null) ? ChatColor.GREEN + "OK" : ChatColor.RED + "MISSING";
                    
                    // Show owner info
                    java.util.UUID owner = store.getLodestoneOwner(id);
                    String ownerName = "Unknown";
                    if (owner != null) {
                        String playerName = org.bukkit.Bukkit.getOfflinePlayer(owner).getName();
                        ownerName = (playerName != null) ? playerName : "Unknown Player";
                    }
                    String accessMode = store.getLodestoneAccessMode(id);
                    
                    if (friendly != null && !friendly.isBlank()) {
                        p.sendMessage(ChatColor.GRAY + "  #" + (i+1) + " " + ChatColor.AQUA + friendly + ChatColor.GRAY + " (" + ChatColor.YELLOW + id + ChatColor.GRAY + ") [" + status + ChatColor.GRAY + "]");
                    } else {
                        p.sendMessage(ChatColor.GRAY + "  #" + (i+1) + " " + ChatColor.YELLOW + id + ChatColor.GRAY + " [" + status + ChatColor.GRAY + "]");
                    }
                    p.sendMessage(ChatColor.GRAY + "      Owner: " + ChatColor.AQUA + ownerName + ChatColor.GRAY + " | Access: " + ChatColor.YELLOW + accessMode.toUpperCase());
                }
                return true;
            }
            case "tp" -> {
                if (args.length < 2) {
                    p.sendMessage(ChatColor.RED + "Usage: /" + label + " tp <name|#|id>");
                    return true;
                }
                if (list.isEmpty()) {
                    p.sendMessage(ChatColor.RED + "You have no binds. Sneak-right-click a Super Lodestone first.");
                    return true;
                }
                String sel = mergeArgs(args, 1);
                String id = selectIdByAny(p, list, sel, store);
                if (id == null) {
                    p.sendMessage(ChatColor.RED + "No match: " + sel);
                    return true;
                }
                Location l = store.getLodestones().get(id);
                if (l == null || l.getWorld() == null) {
                    p.sendMessage(ChatColor.RED + "That Super Lodestone is missing or in an unloaded world.");
                    // Remove the broken bind automatically
                    java.util.List<String> actualList = store.getBinds().get(p.getUniqueId());
                    if (actualList != null) {
                        actualList.remove(id);
                    }
                    myNames.remove(id);
                    // Remove bind timestamp
                    java.util.Map<String, Long> playerBindTimestamps = store.getBindTimestamps().get(p.getUniqueId());
                    if (playerBindTimestamps != null) {
                        playerBindTimestamps.remove(id);
                    }
                    p.sendMessage(ChatColor.GRAY + "Removed broken bind from your list.");
                    return true;
                }
                Location dest = l.clone().add(0.5, 1.1, 0.5);
                p.teleportAsync(dest);
                p.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                String nm = myNames.get(id);
                p.sendMessage(ChatColor.GOLD + "Teleported to " + (nm != null && !nm.isBlank() ? ChatColor.AQUA + nm + ChatColor.GRAY + " (" + ChatColor.YELLOW + id + ChatColor.GRAY + ")" : ChatColor.YELLOW + id));
                return true;
            }
            case "unbind" -> {
                if (args.length < 2) {
                    p.sendMessage(ChatColor.RED + "Usage: /" + label + " unbind <name|#|id>");
                    return true;
                }
                if (list.isEmpty()) {
                    p.sendMessage(ChatColor.RED + "You have no binds.");
                    return true;
                }
                String sel = mergeArgs(args, 1);
                String id = selectIdByAny(p, list, sel, store);
                if (id == null) {
                    p.sendMessage(ChatColor.RED + "No match: " + sel);
                    return true;
                }
                // Remove from actual storage list (not the sorted view)
                java.util.List<String> actualList = store.getBinds().get(p.getUniqueId());
                if (actualList != null) {
                    actualList.remove(id);
                }
                myNames.remove(id);
                // Remove bind timestamp
                java.util.Map<String, Long> playerBindTimestamps = store.getBindTimestamps().get(p.getUniqueId());
                if (playerBindTimestamps != null) {
                    playerBindTimestamps.remove(id);
                }
                p.sendMessage(ChatColor.YELLOW + "Unbound: " + (sel));
                return true;
            }
            case "name" -> {
                if (args.length < 3) {
                    p.sendMessage(ChatColor.RED + "Usage: /" + label + " name <name|#|id> <New Name|- >");
                    return true;
                }
                String sel = args[1];
                String id = selectIdByAny(p, list, sel, store);
                if (id == null) {
                    p.sendMessage(ChatColor.RED + "No match: " + sel);
                    return true;
                }
                String newName = mergeArgs(args, 2);
                if (newName.equals("-") || newName.equalsIgnoreCase("clear")) {
                    myNames.remove(id);
                    p.sendMessage(ChatColor.YELLOW + "Cleared name for " + ChatColor.GRAY + id);
                } else {
                    myNames.put(id, newName);
                    p.sendMessage(ChatColor.YELLOW + "Named " + ChatColor.GRAY + id + ChatColor.YELLOW + " → " + ChatColor.AQUA + newName);
                }
                // Make sure the map is saved into storage
                store.getNames().put(p.getUniqueId(), myNames);
                return true;
            }
            case "manage" -> {
                // Show lodestones owned by the player (sorted by timestamp, newest first)
                java.util.List<String> ownedLodestones = store.getSortedOwnedLodestones(p.getUniqueId());
                
                if (ownedLodestones.isEmpty()) {
                    p.sendMessage(ChatColor.RED + "You don't own any Super Lodestones.");
                    return true;
                }
                
                if (args.length == 1) {
                    p.sendMessage(ChatColor.YELLOW + "Your owned Super Lodestones (newest first):");
                    for (int i = 0; i < ownedLodestones.size(); i++) {
                        String id = ownedLodestones.get(i);
                        String accessMode = store.getLodestoneAccessMode(id);
                        Location l = store.getLodestones().get(id);
                        String status = (l != null && l.getWorld() != null) ? ChatColor.GREEN + "OK" : ChatColor.RED + "MISSING";
                        
                        // Show how many players have bound to this lodestone
                        int bindCount = store.getPlayersWithBind(id).size();
                        
                        p.sendMessage(ChatColor.GRAY + "  #" + (i+1) + " " + ChatColor.YELLOW + id + ChatColor.GRAY + " [" + status + ChatColor.GRAY + "] - " + ChatColor.AQUA + accessMode.toUpperCase());
                        p.sendMessage(ChatColor.GRAY + "      " + bindCount + " player(s) bound to this lodestone");
                    }
                    p.sendMessage(ChatColor.GRAY + "Use: /" + label + " manage <#> <public|private>");
                    return true;
                }
                
                if (args.length >= 3) {
                    try {
                        int idx = Integer.parseInt(args[1]);
                        if (idx >= 1 && idx <= ownedLodestones.size()) {
                            String id = ownedLodestones.get(idx - 1);
                            String newMode = args[2].toLowerCase();
                            
                            if (!newMode.equals("public") && !newMode.equals("private")) {
                                p.sendMessage(ChatColor.RED + "Access mode must be 'public' or 'private'.");
                                return true;
                            }
                            
                            // Verify the lodestone still exists
                            if (!store.getLodestones().containsKey(id)) {
                                p.sendMessage(ChatColor.RED + "That lodestone no longer exists.");
                                return true;
                            }
                            
                            store.setLodestoneAccessMode(id, newMode);
                            p.sendMessage(ChatColor.GREEN + "Set access mode of lodestone " + ChatColor.YELLOW + id + ChatColor.GREEN + " to " + ChatColor.AQUA + newMode.toUpperCase());
                            return true;
                        }
                    } catch (NumberFormatException ignored) {}
                    p.sendMessage(ChatColor.RED + "Invalid lodestone number.");
                    return true;
                }
                
                p.sendMessage(ChatColor.RED + "Usage: /" + label + " manage <#> <public|private>");
                return true;
            }
            case "users" -> {
                if (args.length < 2) {
                    p.sendMessage(ChatColor.RED + "Usage: /" + label + " users <lodestone#>");
                    p.sendMessage(ChatColor.GRAY + "Shows which players have bound to your lodestone.");
                    return true;
                }
                
                // Get owned lodestones sorted by timestamp
                java.util.List<String> ownedLodestones = store.getSortedOwnedLodestones(p.getUniqueId());
                
                if (ownedLodestones.isEmpty()) {
                    p.sendMessage(ChatColor.RED + "You don't own any Super Lodestones.");
                    return true;
                }
                
                try {
                    int idx = Integer.parseInt(args[1]);
                    if (idx >= 1 && idx <= ownedLodestones.size()) {
                        String lodestoneId = ownedLodestones.get(idx - 1);
                        
                        // Verify the lodestone still exists
                        if (!store.getLodestones().containsKey(lodestoneId)) {
                            p.sendMessage(ChatColor.RED + "That lodestone no longer exists.");
                            return true;
                        }
                        
                        java.util.List<UUID> boundPlayers = store.getPlayersWithBind(lodestoneId);
                        
                        if (boundPlayers.isEmpty()) {
                            p.sendMessage(ChatColor.YELLOW + "No players have bound to lodestone " + ChatColor.AQUA + "#" + idx + ChatColor.YELLOW + " (" + lodestoneId + ")");
                            return true;
                        }
                        
                        p.sendMessage(ChatColor.YELLOW + "Players bound to lodestone " + ChatColor.AQUA + "#" + idx + ChatColor.YELLOW + " (" + lodestoneId + "):");
                        
                        for (UUID playerId : boundPlayers) {
                            String playerName = "Unknown Player";
                            String onlinePlayerName = org.bukkit.Bukkit.getOfflinePlayer(playerId).getName();
                            if (onlinePlayerName != null) {
                                playerName = onlinePlayerName;
                            }
                            
                            long bindTimestamp = store.getBindTimestamp(playerId, lodestoneId);
                            java.time.LocalDateTime bindTime = java.time.LocalDateTime.ofInstant(
                                java.time.Instant.ofEpochMilli(bindTimestamp),
                                java.time.ZoneId.systemDefault()
                            );
                            String timeStr = bindTime.format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm"));
                            
                            // Check if player has a custom name for this lodestone
                            java.util.Map<String, String> playerNames = store.getNames().getOrDefault(playerId, new java.util.HashMap<>());
                            String customName = playerNames.get(lodestoneId);
                            
                            if (customName != null && !customName.isBlank()) {
                                p.sendMessage(ChatColor.GRAY + "  • " + ChatColor.AQUA + playerName + ChatColor.GRAY + " (named it: " + ChatColor.YELLOW + customName + ChatColor.GRAY + ") - " + timeStr);
                            } else {
                                p.sendMessage(ChatColor.GRAY + "  • " + ChatColor.AQUA + playerName + ChatColor.GRAY + " - " + timeStr);
                            }
                        }
                        
                        return true;
                    } else {
                        p.sendMessage(ChatColor.RED + "Invalid lodestone number. Use /sl manage to see your lodestones.");
                        return true;
                    }
                } catch (NumberFormatException ex) {
                    p.sendMessage(ChatColor.RED + "Invalid number. Usage: /" + label + " users <lodestone#>");
                    return true;
                }
            }
            case "admin" -> {
                if (!p.hasPermission("superlodestone.admin")) {
                    p.sendMessage(ChatColor.RED + "You don't have permission to use admin commands.");
                    return true;
                }
                
                if (args.length == 1) {
                    p.sendMessage(ChatColor.YELLOW + "Admin commands:");
                    p.sendMessage(ChatColor.GRAY + "/" + label + " admin reload" + ChatColor.DARK_GRAY + " — Reload configuration");
                    p.sendMessage(ChatColor.GRAY + "/" + label + " admin stats" + ChatColor.DARK_GRAY + " — Show plugin statistics");
                    return true;
                }
                
                String adminSub = args[1].toLowerCase();
                switch (adminSub) {
                    case "reload" -> {
                        SuperLodestonePlugin.get().reloadConfig();
                        p.sendMessage(ChatColor.GREEN + "Configuration reloaded.");
                        return true;
                    }
                    case "stats" -> {
                        int totalLodestones = store.getLodestones().size();
                        int totalBinds = store.getBinds().values().stream().mapToInt(java.util.List::size).sum();
                        int uniquePlayers = store.getBinds().size();
                        
                        p.sendMessage(ChatColor.YELLOW + "=== Super Lodestone Statistics ===");
                        p.sendMessage(ChatColor.GRAY + "Total lodestones: " + ChatColor.AQUA + totalLodestones);
                        p.sendMessage(ChatColor.GRAY + "Total binds: " + ChatColor.AQUA + totalBinds);
                        p.sendMessage(ChatColor.GRAY + "Players with binds: " + ChatColor.AQUA + uniquePlayers);
                        p.sendMessage(ChatColor.GRAY + "Max binds per player: " + ChatColor.AQUA + SuperLodestonePlugin.get().getConfig().getInt("max-binds", 8));
                        return true;
                    }
                    default -> {
                        p.sendMessage(ChatColor.RED + "Unknown admin subcommand.");
                        return true;
                    }
                }
            }
            default -> {
                p.sendMessage(ChatColor.RED + "Unknown subcommand.");
                return true;
            }
        }
    }

    private String mergeArgs(String[] args, int from) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (i > from) sb.append(' ');
            sb.append(args[i]);
        }
        return sb.toString();
    }

    private String selectIdByAny(Player p, java.util.List<String> sortedList, String sel, YamlStorage store) {
        // Try index (1-based) - this now works correctly with the sorted list
        try {
            int idx = Integer.parseInt(sel);
            if (idx >= 1 && idx <= sortedList.size()) return sortedList.get(idx - 1);
        } catch (NumberFormatException ignored) {}

        // Try exact friendly name / prefix match
        java.util.Map<String,String> my = store.getNames().getOrDefault(p.getUniqueId(), new java.util.HashMap<>());
        for (java.util.Map.Entry<String,String> e : my.entrySet()) {
            if (e.getValue() != null && e.getValue().equalsIgnoreCase(sel) && sortedList.contains(e.getKey())) {
                return e.getKey();
            }
        }
        for (java.util.Map.Entry<String,String> e : my.entrySet()) {
            if (e.getValue() != null && e.getValue().toLowerCase(Locale.ROOT).startsWith(sel.toLowerCase(Locale.ROOT)) && sortedList.contains(e.getKey())) {
                return e.getKey();
            }
        }

        // Try exact id / prefix id
        for (String id : sortedList) if (id.equalsIgnoreCase(sel)) return id;
        for (String id : sortedList) if (id.toLowerCase(Locale.ROOT).startsWith(sel.toLowerCase(Locale.ROOT))) return id;

        return null;
    }
}
