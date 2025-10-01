package com.emirhangumus.superlodestone;

import com.emirhangumus.superlodestone.commands.SLCommand;
import com.emirhangumus.superlodestone.listeners.LodeListeners;
import com.emirhangumus.superlodestone.storage.YamlStorage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.ChatColor;

public final class SuperLodestonePlugin extends JavaPlugin {

    public static NamespacedKey KEY_ITEM;
    private static SuperLodestonePlugin instance;
    private YamlStorage storage;

    public static SuperLodestonePlugin get() { return instance; }
    public YamlStorage storage() { return storage; }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        KEY_ITEM = new NamespacedKey(this, "super_lodestone");

        storage = new YamlStorage(this);
        storage.loadAll();

        // Register events & command
        Bukkit.getPluginManager().registerEvents(new LodeListeners(), this);
        getCommand("sl").setExecutor(new SLCommand());

        // Register crafting recipe: Pearls around Lodestone
        registerRecipe();
        getLogger().info("SuperLodestone enabled. Lodestones: " + storage.getLodestones().size());
    }

    @Override
    public void onDisable() {
        storage.saveAll();
    }

    private void registerRecipe() {
        ItemStack result = new ItemStack(Material.LODESTONE, 1);
        ItemMeta meta = result.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "Super Lodestone");
        meta.getPersistentDataContainer().set(KEY_ITEM, PersistentDataType.BYTE, (byte)1);
        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(ChatColor.GRAY + "Teleport anchor");
        lore.add(ChatColor.DARK_GRAY + "Sneak-right-click to bind");
        lore.add(ChatColor.DARK_GRAY + "Right-click to view info");
        meta.setLore(lore);
        result.setItemMeta(meta);

        // New crafting recipe: 1 netherite ingot, 2 blaze rods, 2 enderpearls, 2 eye of enders, 1 diamond block and 1 lodestone
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, "super_lodestone"), result);
        recipe.shape("BEB","DLD","NPN");
        recipe.setIngredient('B', new RecipeChoice.MaterialChoice(Material.BLAZE_ROD));
        recipe.setIngredient('E', new RecipeChoice.MaterialChoice(Material.ENDER_EYE));
        recipe.setIngredient('D', new RecipeChoice.MaterialChoice(Material.DIAMOND_BLOCK));
        recipe.setIngredient('L', new RecipeChoice.MaterialChoice(Material.LODESTONE));
        recipe.setIngredient('N', new RecipeChoice.MaterialChoice(Material.NETHERITE_SCRAP));
        recipe.setIngredient('P', new RecipeChoice.MaterialChoice(Material.ENDER_PEARL));
        Bukkit.addRecipe(recipe);
    }
}
