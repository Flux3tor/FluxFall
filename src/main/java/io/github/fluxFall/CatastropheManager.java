package io.github.fluxFall;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class CatastropheManager {

    public enum Catastrophe {
        METEOR(     "§6§l☄ METEOR SHOWER",   "§eTNT raining from the sky — MOVE!"),
        FIRESTORM(  "§c§l🔥 FIRESTORM",       "§cFire everywhere — don't stop moving!"),
        FLOOD(      "§b§l🌊 FLOOD",           "§bWater rushes in — the lava fights back!"),
        DARKNESS(   "§8§l🌑 DARKNESS",        "§8You can't see. Something is coming."),
        POISON(     "§2§l☠ POISON CLOUD",    "§2The air is toxic. Find a chest!"),
        LIGHTNING(  "§e§l⚡ LIGHTNING STORM", "§eLightning strikes everywhere!"),
        WINDY(      "§f§l💨 WIND BLAST",      "§fEveryone gets launched into the air!");

        public final String title;
        public final String desc;

        Catastrophe(String title, String desc) {
            this.title = title;
            this.desc = desc;
        }
    }

    private final FluxFall plugin;
    private final IslandGenerator island;
    private final Random random = new Random();
    private Catastrophe last = null;

    public CatastropheManager(FluxFall plugin, IslandGenerator island) {
        this.plugin = plugin;
        this.island = island;
    }

    public Catastrophe triggerRandom(List<UUID> alive) {
        Catastrophe[] all = Catastrophe.values();
        Catastrophe next;
        do { next = all[random.nextInt(all.length)]; } while (next == last);
        last = next;
        announce(next, alive);
        trigger(next, alive);
        return next;
    }

    private void announce(Catastrophe c, List<UUID> alive) {
        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§7§m──────────────────────────────");
        Bukkit.broadcastMessage("    " + c.title);
        Bukkit.broadcastMessage("    " + c.desc);
        Bukkit.broadcastMessage("§7§m──────────────────────────────");
        Bukkit.broadcastMessage(" ");
        for (UUID id : alive) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.getWorld().playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.5f, 0.5f);
        }
    }

    private void trigger(Catastrophe c, List<UUID> alive) {
        switch (c) {
            case METEOR    -> meteor(alive);
            case FIRESTORM -> firestorm(alive);
            case FLOOD     -> flood(alive);
            case DARKNESS  -> darkness(alive);
            case POISON    -> poison(alive);
            case LIGHTNING -> lightning(alive);
            case WINDY     -> windy(alive);
        }
    }

    private void meteor(List<UUID> alive) {
        World w = island.getWorld();
        int cx = island.getCx(), cy = island.getCy(), cz = island.getCz();
        int r = island.getRadius();
        for (int wave = 0; wave < 5; wave++) {
            new BukkitRunnable() {
                @Override public void run() {
                    for (int i = 0; i < 2; i++) {
                        double angle = random.nextDouble() * 2 * Math.PI;
                        double dist = random.nextDouble() * (r - 4);
                        int x = (int) (dist * Math.cos(angle));
                        int z = (int) (dist * Math.sin(angle));
                        TNTPrimed tnt = (TNTPrimed) w.spawnEntity(
                                new Location(w, cx + x + 0.5, cy + 30, cz + z + 0.5),
                                EntityType.TNT
                        );
                        tnt.setFuseTicks(40 + random.nextInt(20));
                    }
                }
            }.runTaskLater(plugin, wave * 20L);
        }
    }

    private void firestorm(List<UUID> alive) {
        World w = island.getWorld();
        int cx = island.getCx(), cy = island.getCy(), cz = island.getCz();
        int r = island.getRadius();
        List<Location> placed = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double dist = random.nextDouble() * (r - 2);
            int x = (int) (dist * Math.cos(angle));
            int z = (int) (dist * Math.sin(angle));
            for (int y = cy + 15; y >= cy; y--) {
                Block b = w.getBlockAt(cx + x, y, cz + z);
                if (b.getType() == Material.AIR) {
                    b.setType(Material.FIRE, false);
                    placed.add(b.getLocation());
                    break;
                }
            }
        }
        new BukkitRunnable() {
            @Override public void run() {
                for (Location loc : placed)
                    if (loc.getBlock().getType() == Material.FIRE)
                        loc.getBlock().setType(Material.AIR, false);
            }
        }.runTaskLater(plugin, 200L);
    }

    private void flood(List<UUID> alive) {
        World w = island.getWorld();
        int cx = island.getCx(), cy = island.getCy(), cz = island.getCz();
        int r = island.getRadius();
        List<Location> placed = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (Math.sqrt(x * x + z * z) > r - 2) continue;
                for (int y = cy + 1; y <= cy + 3; y++) {
                    Block b = w.getBlockAt(cx + x, y, cz + z);
                    if (b.getType() == Material.AIR) {
                        b.setType(Material.WATER, false);
                        placed.add(b.getLocation());
                        break;
                    }
                }
            }
        }
        for (UUID id : alive) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.getWorld().playSound(p.getLocation(), Sound.WEATHER_RAIN, 1f, 0.7f);
        }
        new BukkitRunnable() {
            @Override public void run() {
                for (Location loc : placed)
                    if (loc.getBlock().getType() == Material.WATER)
                        loc.getBlock().setType(Material.AIR, false);
            }
        }.runTaskLater(plugin, 300L);
    }

    private void darkness(List<UUID> alive) {
        for (UUID id : new ArrayList<>(alive)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 200, 0, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, false, false));
            for (int i = 0; i < 2; i++) {
                int ox = random.nextInt(7) - 3;
                int oz = random.nextInt(7) - 3;
                Location spawn = p.getLocation().add(ox, 0, oz);
                if (spawn.getBlock().getType() == Material.AIR)
                    p.getWorld().spawnEntity(spawn, EntityType.ZOMBIE);
            }
            p.getWorld().playSound(p.getLocation(), Sound.AMBIENT_CAVE, 1f, 0.5f);
        }
    }

    private void poison(List<UUID> alive) {
        for (UUID id : new ArrayList<>(alive)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            p.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 160, 0, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 0, false, false));
            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WITCH_AMBIENT, 1f, 1f);
        }
    }

    private void lightning(List<UUID> alive) {
        World w = island.getWorld();
        int cx = island.getCx(), cy = island.getCy(), cz = island.getCz();
        int r = island.getRadius();
        for (int i = 0; i < 15; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double dist = random.nextDouble() * r;
            int x = (int) (dist * Math.cos(angle));
            int z = (int) (dist * Math.sin(angle));
            w.strikeLightning(new Location(w, cx + x + 0.5, cy + 10, cz + z + 0.5));
        }
    }

    private void windy(List<UUID> alive) {
        for (UUID id : new ArrayList<>(alive)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            double angle = random.nextDouble() * 2 * Math.PI;
            double power = 1.2 + random.nextDouble() * 0.8;
            p.setVelocity(new org.bukkit.util.Vector(
                    Math.cos(angle) * power,
                    0.8 + random.nextDouble() * 0.4,
                    Math.sin(angle) * power
            ));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, false, false));
            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 1f, 0.5f);
        }
    }
}