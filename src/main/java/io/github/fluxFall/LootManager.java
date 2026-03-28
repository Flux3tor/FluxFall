package io.github.fluxFall;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class LootManager {

    private final FluxFall plugin;
    private final IslandGenerator island;
    private final Random random = new Random();

    public LootManager(FluxFall plugin, IslandGenerator island) {
        this.plugin = plugin;
        this.island = island;
    }

    public void fillChests() {
        for (Location loc : island.getChestLocations()) {
            Block b = loc.getBlock();
            if (!(b.getState() instanceof Chest chest)) continue;
            Inventory inv = chest.getInventory();
            inv.clear();
            int count = 5 + random.nextInt(4);
            Set<Integer> used = new HashSet<>();
            for (int i = 0; i < count; i++) {
                int slot;
                do { slot = random.nextInt(27); } while (used.contains(slot));
                used.add(slot);
                inv.setItem(slot, randomItem());
            }
            chest.update();
        }
    }

    public ItemStack randomItem() {
        int roll = random.nextInt(100);
        if (roll < 5)  return makeSword(Material.DIAMOND_SWORD, "§b⚔ Diamond Sword", 0);
        if (roll < 15) return makeSword(Material.IRON_SWORD, "§7⚔ Iron Sword", 0);
        if (roll < 25) return makeSword(Material.IRON_SWORD, "§e⚔ Sharp Iron Sword", 2);
        if (roll < 35) return makePotion("§e⚡ Speed Potion", PotionEffectType.SPEED, 600, 1);
        if (roll < 45) return makePotion("§c💪 Strength Potion", PotionEffectType.STRENGTH, 400, 1);
        if (roll < 55) return makePotion("§d❤ Healing Potion", PotionEffectType.INSTANT_HEALTH, 1, 2);
        if (roll < 65) return makePotion("§b🛡 Resistance Potion", PotionEffectType.RESISTANCE, 400, 1);
        if (roll < 72) return makeItem(Material.GOLDEN_APPLE, "§6🍎 Golden Apple", 1);
        if (roll < 79) return makeItem(Material.ENCHANTED_GOLDEN_APPLE, "§5🍎 God Apple", 1);
        if (roll < 85) return makeItem(Material.BOW, "§a🏹 Bow", 1);
        if (roll < 92) return makeItem(Material.ARROW, "§7Arrow", 12);
        return makeItem(Material.COOKED_BEEF, "§e🍖 Steak", 6);
    }

    private ItemStack makeSword(Material mat, String name, int sharpness) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        if (sharpness > 0) item.addEnchantment(Enchantment.SHARPNESS, sharpness);
        return item;
    }

    private ItemStack makePotion(String name, PotionEffectType effect, int duration, int amp) {
        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setDisplayName(name);
        meta.addCustomEffect(new PotionEffect(effect, duration, amp), true);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeItem(Material mat, String name, int amount) {
        ItemStack item = new ItemStack(mat, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    public void startSkyDrops(List<UUID> alive) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (alive.isEmpty()) { cancel(); return; }
                dropFromSky();
                Bukkit.broadcastMessage("§6§l★ SKY DROP! §r§eItems falling — grab them fast!");
            }
        }.runTaskTimer(plugin, 1200L, 1200L);
    }

    private void dropFromSky() {
        World w = island.getWorld();
        int cx = island.getCx(), cy = island.getCy(), cz = island.getCz();
        int r = island.getRadius();
        for (int i = 0; i < 6; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double dist = random.nextDouble() * (r - 6);
            int x = (int) (dist * Math.cos(angle));
            int z = (int) (dist * Math.sin(angle));
            Location loc = new Location(w, cx + x + 0.5, cy + 35, cz + z + 0.5);
            Item item = w.dropItem(loc, randomItem());
            item.setVelocity(new Vector(0, -0.15, 0));
            item.setGlowing(true);
            item.setCustomName("§6§l★ SKY DROP ★");
            item.setCustomNameVisible(true);
        }
    }
}