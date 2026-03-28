package io.github.fluxFall;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class GameManager implements Listener {

    private final FluxFall plugin;
    private GameState state = GameState.WAITING;
    private final List<UUID> alive = new ArrayList<>();

    private final MutationManager mutations = new MutationManager();
    private final BountyManager bounty = new BountyManager();
    private final FluxScoreboard scoreboard = new FluxScoreboard();

    private IslandGenerator island;
    private CatastropheManager catastrophes;
    private LootManager loot;

    private int round = 0;
    private String currentCat = null;
    private String currentMut = null;

    private BukkitRunnable lavaTask = null;
    private int lavaSpeed = 60; // ticks between lava blocks (starts slow)

    public GameManager(FluxFall plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        p.sendMessage(" ");
        p.sendMessage("§6§l★ FLUXFALL §r§7by Flux3tor");
        p.sendMessage("§7The floor turns to lava. Last one standing wins.");
        p.sendMessage("§7Type §e/fluxfall start §7to begin!");
        p.sendMessage(" ");
        if (state == GameState.WAITING) alive.add(p.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        alive.remove(e.getPlayer().getUniqueId());
        if (state == GameState.RUNNING) checkWin();
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        if (state != GameState.RUNNING || !alive.contains(victim.getUniqueId())) return;

        alive.remove(victim.getUniqueId());
        Player killer = victim.getKiller();

        if (killer != null && !killer.equals(victim)) {
            bounty.onKill(killer, victim);
            Bukkit.broadcastMessage("§c✖ §f" + victim.getName() +
                    " §7was eliminated by §e" + killer.getName() +
                    " §8(" + alive.size() + " left)");
        } else {
            Bukkit.broadcastMessage("§c✖ §f" + victim.getName() +
                    " §7touched the lava §8(" + alive.size() + " left)");
        }

        checkWin();
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (state == GameState.RUNNING && !alive.contains(p.getUniqueId())) {
            new BukkitRunnable() {
                @Override public void run() {
                    p.setGameMode(GameMode.SPECTATOR);
                    p.sendMessage("§cYou're out! Watch the chaos as a spectator...");
                    scoreboard.clear(p);
                }
            }.runTaskLater(plugin, 1L);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {
        if (state == GameState.COUNTDOWN || state == GameState.WAITING)
            e.setCancelled(true);
    }

    public void startGame() {
        if (state != GameState.WAITING) {
            Bukkit.broadcastMessage("§cA game is already running!");
            return;
        }
        state = GameState.COUNTDOWN;

        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§6§l╔════════════════════════╗");
        Bukkit.broadcastMessage("§6§l║   FLUXFALL IS STARTING  ║");
        Bukkit.broadcastMessage("§6§l╚════════════════════════╝");
        Bukkit.broadcastMessage("§7Building the island...");

        World w = Bukkit.getWorlds().get(0);
        island = new IslandGenerator(w, 0, 100, 0, 28);
        island.generate();
        catastrophes = new CatastropheManager(plugin, island);
        loot = new LootManager(plugin, island);
        loot.fillChests();

        Bukkit.broadcastMessage("§a§lIsland ready!");

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.teleport(island.getRandomSpawn());
            p.setGameMode(GameMode.SURVIVAL);
            p.setHealth(20);
            p.setFoodLevel(20);
            p.setSaturation(20);
            p.getInventory().clear();
            p.getInventory().setItem(0, new ItemStack(Material.WOODEN_SWORD));
            p.getInventory().setItem(1, new ItemStack(Material.BREAD, 8));
        }

        new BukkitRunnable() {
            int count = 10;
            @Override public void run() {
                if (count <= 0) { beginGame(); cancel(); return; }
                if (count <= 3 || count == 5 || count == 10)
                    Bukkit.broadcastMessage("§e§lStarting in §6§l" + count + "§e§l...");
                count--;
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void beginGame() {
        state = GameState.RUNNING;
        round = 0;
        lavaSpeed = 60;
        alive.clear();
        bounty.clear();

        for (Player p : Bukkit.getOnlinePlayers()) alive.add(p.getUniqueId());

        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§c§l╔══════════════════════════════╗");
        Bukkit.broadcastMessage("§c§l║  THE FLOOR IS TURNING TO LAVA ║");
        Bukkit.broadcastMessage("§c§l╚══════════════════════════════╝");
        Bukkit.broadcastMessage("§7Stay off the ground. Last one alive wins.");
        Bukkit.broadcastMessage("§7Grab §6chests §7and §6sky drops §7for weapons.");
        Bukkit.broadcastMessage("§7Get §c2+ kills §7to get a §6bounty §7placed on you.");
        Bukkit.broadcastMessage(" ");

        MutationManager.Mutation m = mutations.applyRandom(alive);
        currentMut = m.name;
        Bukkit.broadcastMessage("§b§l✦ FIRST MUTATION: §r§b" + m.name);
        Bukkit.broadcastMessage("  §7" + m.desc);
        Bukkit.broadcastMessage(" ");

        startLavaLoop();
        startCatastropheLoop();
        startMutationLoop();
        startScoreboardLoop();
        loot.startSkyDrops(alive);

        new BukkitRunnable() {
            @Override public void run() {
                if (state == GameState.RUNNING) {
                    Bukkit.broadcastMessage("§4§l★ TIME'S UP! The island is fully consumed! ★");
                    endDraw();
                }
            }
        }.runTaskLater(plugin, 12000L);
    }

    private void startLavaLoop() {
        lavaTask = new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }

                List<Location> floor = island.getFloorBlocks();
                if (floor.isEmpty()) { cancel(); return; }

                Location target = floor.get(new Random().nextInt(floor.size()));
                island.turnBlockToLava(target);
                floor.remove(target);
            }
        };
        lavaTask.runTaskTimer(plugin, 100L, lavaSpeed);

        new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                if (lavaSpeed > 10) {
                    lavaSpeed = Math.max(10, lavaSpeed - 10);
                    // Restart lava loop faster
                    if (lavaTask != null) lavaTask.cancel();
                    startLavaLoop();
                    Bukkit.broadcastMessage("§c§l⚠ The lava is spreading faster! ⚠");
                }
            }
        }.runTaskTimer(plugin, 2400L, 2400L); // every 2 minutes
    }

    private void startCatastropheLoop() {
        // Warning 5s before
        new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                for (UUID id : alive) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) {
                        p.sendMessage("§e§l⚠ Something is about to happen...");
                        p.getWorld().playSound(p.getLocation(),
                                Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 0.6f);
                    }
                }
            }
        }.runTaskTimer(plugin, 500L, 600L);

        new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                round++;
                CatastropheManager.Catastrophe c = catastrophes.triggerRandom(alive);
                currentCat = c.name().charAt(0) + c.name().substring(1).toLowerCase();
            }
        }.runTaskTimer(plugin, 600L, 600L);
    }

    private void startMutationLoop() {
        new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                MutationManager.Mutation m = mutations.applyRandom(alive);
                currentMut = m.name;
                Bukkit.broadcastMessage(" ");
                Bukkit.broadcastMessage("§b§l✦ MUTATION SHIFT: §r§b" + m.name);
                Bukkit.broadcastMessage("  §7" + m.desc);
                Bukkit.broadcastMessage(" ");
            }
        }.runTaskTimer(plugin, 1200L, 1200L); // every 60s
    }

    private void startScoreboardLoop() {
        new BukkitRunnable() {
            @Override public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                scoreboard.update(alive, round, currentCat, currentMut, bounty);
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void checkWin() {
        if (alive.size() == 1) {
            Player winner = Bukkit.getPlayer(alive.get(0));
            endWin(winner);
        } else if (alive.isEmpty()) {
            endDraw();
        }
    }

    private void endWin(Player winner) {
        if (state == GameState.ENDING) return;
        state = GameState.ENDING;

        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§6§l╔════════════════════════════╗");
        Bukkit.broadcastMessage("§6§l║       FLUXFALL  OVER!        ║");
        Bukkit.broadcastMessage("§6§l╚════════════════════════════╝");
        if (winner != null) {
            Bukkit.broadcastMessage("§e§l🏆 " + winner.getName() + " §6§lSURVIVED THE FLUXFALL!");
            winner.sendMessage("§a§lYou are the last one standing. GG!");
        }
        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§e§lKill Leaderboard:");
        Bukkit.broadcastMessage(bounty.getLeaderboard());
        Bukkit.broadcastMessage(" ");

        for (Player p : Bukkit.getOnlinePlayers())
            p.getWorld().playSound(p.getLocation(),
                    Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);

        new BukkitRunnable() {
            @Override public void run() { reset(); }
        }.runTaskLater(plugin, 300L);
    }

    private void endDraw() {
        if (state == GameState.ENDING) return;
        state = GameState.ENDING;

        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§c§l★ THE LAVA CONSUMED EVERYONE. NO SURVIVORS. ★");
        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§e§lKill Leaderboard:");
        Bukkit.broadcastMessage(bounty.getLeaderboard());

        new BukkitRunnable() {
            @Override public void run() { reset(); }
        }.runTaskLater(plugin, 300L);
    }

    public void forceStop() {
        if (state == GameState.WAITING) return;
        Bukkit.broadcastMessage("§c§lGame force stopped by admin.");
        reset();
    }

    private void reset() {
        state = GameState.WAITING;
        round = 0;
        currentCat = null;
        currentMut = null;
        alive.clear();
        bounty.clear();
        mutations.clear(new ArrayList<>());
        if (lavaTask != null) lavaTask.cancel();

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.setGameMode(GameMode.SURVIVAL);
            scoreboard.clear(p);
            alive.add(p.getUniqueId());
        }

        Bukkit.broadcastMessage("§7Game reset. Type §e/fluxfall start §7to play again!");
    }

    public boolean isGameRunning() { return state == GameState.RUNNING; }
}