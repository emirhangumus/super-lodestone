package com.emirhangumus.superlodestone.storage;

import com.emirhangumus.superlodestone.SuperLodestonePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class YamlStorage {

    private final SuperLodestonePlugin plugin;
    private File dataFile;
    private FileConfiguration data;

    private final Map<String, Location> lodestones = new HashMap<>();
    private final Map<UUID, java.util.List<String>> binds = new HashMap<>();
    private final Map<UUID, java.util.Map<String,String>> names = new HashMap<>();
    private final Map<String, UUID> lodestoneOwners = new HashMap<>(); // lodestone id -> owner UUID
    private final Map<String, String> lodestoneAccessModes = new HashMap<>(); // lodestone id -> "public" or "private"
    private final Map<String, Long> lodestoneTimestamps = new HashMap<>(); // lodestone id -> placement timestamp
    private final Map<UUID, java.util.Map<String, Long>> bindTimestamps = new HashMap<>(); // player UUID -> (lodestone id -> bind timestamp)

    public YamlStorage(SuperLodestonePlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
    }

    public void loadAll() {
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        if (!dataFile.exists()) try { dataFile.createNewFile(); } catch (IOException ignored) {}
        data = YamlConfiguration.loadConfiguration(dataFile);

        lodestones.clear();
        ConfigurationSection ls = data.getConfigurationSection("lodestones");
        if (ls != null) {
            for (String id : ls.getKeys(false)) {
                String worldName = ls.getString(id + ".world");
                if (worldName != null) {
                    org.bukkit.World world = Bukkit.getWorld(worldName);
                    if (world != null) {
                        int x = ls.getInt(id + ".x"), y = ls.getInt(id + ".y"), z = ls.getInt(id + ".z");
                        lodestones.put(id, new Location(world, x, y, z));
                    } else {
                        plugin.getLogger().warning("World '" + worldName + "' not found for lodestone " + id + ", skipping.");
                    }
                } else {
                    plugin.getLogger().warning("No world specified for lodestone " + id + ", skipping.");
                }
            }
        }
        
        // names
        names.clear();
        ConfigurationSection ns = data.getConfigurationSection("names");
        if (ns != null) {
            for (String uuid : ns.getKeys(false)) {
                try {
                    java.util.Map<String,String> map = new java.util.HashMap<>();
                    ConfigurationSection m = ns.getConfigurationSection(uuid);
                    if (m != null) {
                        for (String id : m.getKeys(false)) {
                            map.put(id, m.getString(id));
                        }
                    }
                    names.put(java.util.UUID.fromString(uuid), map);
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Invalid UUID '" + uuid + "' in names section, skipping.");
                }
            }
        }

        binds.clear();
        ConfigurationSection bs = data.getConfigurationSection("binds");
        if (bs != null) {
            for (String uuid : bs.getKeys(false)) {
                try {
                    java.util.List<String> list = bs.getStringList(uuid);
                    if (list == null) list = new java.util.ArrayList<>();
                    binds.put(java.util.UUID.fromString(uuid), list);
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Invalid UUID '" + uuid + "' in binds section, skipping.");
                }
            }
        }

        // Load lodestone owners
        lodestoneOwners.clear();
        ConfigurationSection os = data.getConfigurationSection("owners");
        if (os != null) {
            for (String id : os.getKeys(false)) {
                String uuidStr = os.getString(id);
                if (uuidStr != null) {
                    try {
                        lodestoneOwners.put(id, UUID.fromString(uuidStr));
                    } catch (IllegalArgumentException ex) {
                        plugin.getLogger().warning("Invalid UUID '" + uuidStr + "' for lodestone owner " + id + ", skipping.");
                    }
                }
            }
        }

        // Load lodestone access modes
        lodestoneAccessModes.clear();
        ConfigurationSection ams = data.getConfigurationSection("access-modes");
        if (ams != null) {
            for (String id : ams.getKeys(false)) {
                String mode = ams.getString(id);
                if (mode != null) {
                    lodestoneAccessModes.put(id, mode);
                }
            }
        }

        // Load lodestone timestamps
        lodestoneTimestamps.clear();
        ConfigurationSection lts = data.getConfigurationSection("lodestone-timestamps");
        if (lts != null) {
            for (String id : lts.getKeys(false)) {
                long timestamp = lts.getLong(id);
                lodestoneTimestamps.put(id, timestamp);
            }
        }

        // Load bind timestamps
        bindTimestamps.clear();
        ConfigurationSection bts = data.getConfigurationSection("bind-timestamps");
        if (bts != null) {
            for (String uuid : bts.getKeys(false)) {
                try {
                    java.util.Map<String, Long> playerBindTimestamps = new java.util.HashMap<>();
                    ConfigurationSection playerSection = bts.getConfigurationSection(uuid);
                    if (playerSection != null) {
                        for (String id : playerSection.getKeys(false)) {
                            long timestamp = playerSection.getLong(id);
                            playerBindTimestamps.put(id, timestamp);
                        }
                    }
                    bindTimestamps.put(java.util.UUID.fromString(uuid), playerBindTimestamps);
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Invalid UUID '" + uuid + "' in bind-timestamps section, skipping.");
                }
            }
        }
    }

    public void saveAll() {
        data.set("lodestones", null);
        for (Map.Entry<String, Location> e : lodestones.entrySet()) {
            String path = "lodestones." + e.getKey();
            Location l = e.getValue();
            if (l != null && l.getWorld() != null) {
                data.set(path + ".world", l.getWorld().getName());
                data.set(path + ".x", l.getBlockX());
                data.set(path + ".y", l.getBlockY());
                data.set(path + ".z", l.getBlockZ());
            } else {
                plugin.getLogger().warning("Skipping save for lodestone " + e.getKey() + " - location or world is null");
            }
        }

        data.set("binds", null);
        for (Map.Entry<java.util.UUID, java.util.List<String>> e : binds.entrySet()) {
            data.set("binds." + e.getKey().toString(), e.getValue());
        }

        data.set("names", null);
        for (Map.Entry<java.util.UUID, java.util.Map<String,String>> e : names.entrySet()) {
            for (Map.Entry<String,String> n : e.getValue().entrySet()) {
                data.set("names." + e.getKey().toString() + "." + n.getKey(), n.getValue());
            }
        }

        // Save lodestone owners
        data.set("owners", null);
        for (Map.Entry<String, UUID> e : lodestoneOwners.entrySet()) {
            data.set("owners." + e.getKey(), e.getValue().toString());
        }

        // Save lodestone access modes
        data.set("access-modes", null);
        for (Map.Entry<String, String> e : lodestoneAccessModes.entrySet()) {
            data.set("access-modes." + e.getKey(), e.getValue());
        }

        // Save lodestone timestamps
        data.set("lodestone-timestamps", null);
        for (Map.Entry<String, Long> e : lodestoneTimestamps.entrySet()) {
            data.set("lodestone-timestamps." + e.getKey(), e.getValue());
        }

        // Save bind timestamps
        data.set("bind-timestamps", null);
        for (Map.Entry<UUID, java.util.Map<String, Long>> e : bindTimestamps.entrySet()) {
            for (Map.Entry<String, Long> bindEntry : e.getValue().entrySet()) {
                data.set("bind-timestamps." + e.getKey().toString() + "." + bindEntry.getKey(), bindEntry.getValue());
            }
        }

        try { data.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public Map<String, Location> getLodestones() { return lodestones; }
    public Map<java.util.UUID, java.util.List<String>> getBinds() { return binds; }
    public Map<java.util.UUID, java.util.Map<String,String>> getNames() { return names; }
    public Map<String, UUID> getLodestoneOwners() { return lodestoneOwners; }
    public Map<String, String> getLodestoneAccessModes() { return lodestoneAccessModes; }
    public Map<String, Long> getLodestoneTimestamps() { return lodestoneTimestamps; }
    public Map<UUID, java.util.Map<String, Long>> getBindTimestamps() { return bindTimestamps; }

    public String idFor(Location l) {
        return l.getWorld().getName() + ":" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ();
    }
    
    public void setLodestoneOwner(String id, UUID owner) {
        lodestoneOwners.put(id, owner);
    }
    
    public void setLodestoneAccessMode(String id, String mode) {
        lodestoneAccessModes.put(id, mode);
    }
    
    public UUID getLodestoneOwner(String id) {
        return lodestoneOwners.get(id);
    }
    
    public String getLodestoneAccessMode(String id) {
        return lodestoneAccessModes.getOrDefault(id, plugin.getConfig().getString("default-access-mode", "private"));
    }
    
    public void setLodestoneTimestamp(String id, long timestamp) {
        lodestoneTimestamps.put(id, timestamp);
    }
    
    public long getLodestoneTimestamp(String id) {
        return lodestoneTimestamps.getOrDefault(id, System.currentTimeMillis());
    }
    
    public void setBindTimestamp(UUID playerId, String lodestoneId, long timestamp) {
        bindTimestamps.computeIfAbsent(playerId, k -> new java.util.HashMap<>()).put(lodestoneId, timestamp);
    }
    
    public long getBindTimestamp(UUID playerId, String lodestoneId) {
        return bindTimestamps.getOrDefault(playerId, new java.util.HashMap<>()).getOrDefault(lodestoneId, System.currentTimeMillis());
    }
    
    // Get players who have bound to a specific lodestone
    public java.util.List<UUID> getPlayersWithBind(String lodestoneId) {
        java.util.List<UUID> players = new java.util.ArrayList<>();
        for (java.util.Map.Entry<UUID, java.util.List<String>> entry : binds.entrySet()) {
            if (entry.getValue().contains(lodestoneId)) {
                players.add(entry.getKey());
            }
        }
        return players;
    }
    
    // Get lodestone IDs sorted by timestamp (newest first) for a player
    public java.util.List<String> getSortedBinds(UUID playerId) {
        java.util.List<String> playerBinds = binds.getOrDefault(playerId, new java.util.ArrayList<>());
        java.util.Map<String, Long> timestamps = bindTimestamps.getOrDefault(playerId, new java.util.HashMap<>());
        
        return playerBinds.stream()
            .sorted((a, b) -> Long.compare(timestamps.getOrDefault(b, 0L), timestamps.getOrDefault(a, 0L)))
            .collect(java.util.stream.Collectors.toList());
    }
    
    // Get owned lodestones sorted by timestamp (newest first)
    public java.util.List<String> getSortedOwnedLodestones(UUID ownerId) {
        java.util.List<String> owned = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, UUID> entry : lodestoneOwners.entrySet()) {
            if (entry.getValue().equals(ownerId)) {
                owned.add(entry.getKey());
            }
        }
        
        return owned.stream()
            .sorted((a, b) -> Long.compare(lodestoneTimestamps.getOrDefault(b, 0L), lodestoneTimestamps.getOrDefault(a, 0L)))
            .collect(java.util.stream.Collectors.toList());
    }
}
