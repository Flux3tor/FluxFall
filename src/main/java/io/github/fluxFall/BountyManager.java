package io.github.fluxFall;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class BountyManager {

    private final Map<UUID, Integer> kills = new HashMap<>();
    private UUID bountyTarget = null;

    public void onKill(Player killer, Player victim) {
        int k = kills.getOrDefault(killer.getUniqueId(), 0) + 1;
        kills.put(killer.getUniqueId(), k);

        killer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, false, false));
        killer.setHealth(Math.min(killer.getHealth() + 4, 20));
        killer.sendMessage("§c§lKILL! §r§7(" + k + " kills) §a+2 hearts");

        if (victim.getUniqueId().equals(bountyTarget)) {
            claimBounty(killer, victim);
            return;
        }

        if (k >= 2 && !killer.getUniqueId().equals(bountyTarget)) {
            bountyTarget = killer.getUniqueId();
            killer.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 9999999, 0, false, false));
            Bukkit.broadcastMessage(" ");
            Bukkit.broadcastMessage("§6§l★ BOUNTY PLACED ★");
            Bukkit.broadcastMessage("§e" + killer.getName() + " §7has §c" + k + " kills §7— they are now the BOUNTY!");
            Bukkit.broadcastMessage("§7Eliminate them for §6Strength + Speed + Regen§7!");
            Bukkit.broadcastMessage(" ");
        }
    }

    private void claimBounty(Player killer, Player victim) {
        bountyTarget = null;
        victim.removePotionEffect(PotionEffectType.GLOWING);
        killer.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 600, 1, false, false));
        killer.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 600, 1, false, false));
        killer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 400, 2, false, false));
        killer.setHealth(20);
        Bukkit.broadcastMessage(" ");
        Bukkit.broadcastMessage("§6§l★ BOUNTY CLAIMED ★");
        Bukkit.broadcastMessage("§e" + killer.getName() + " §7took down the bounty §c" + victim.getName() + "§7!");
        Bukkit.broadcastMessage("§6Reward: Full health + Strength II + Speed II + Regen III!");
        Bukkit.broadcastMessage(" ");
    }

    public boolean isBounty(Player p) { return p.getUniqueId().equals(bountyTarget); }
    public int getKills(UUID id) { return kills.getOrDefault(id, 0); }

    public String getLeaderboard() {
        if (kills.isEmpty()) return "§7No kills this game.";
        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(kills.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        int rank = 1;
        for (Map.Entry<UUID, Integer> e : sorted) {
            Player p = Bukkit.getPlayer(e.getKey());
            String name = p != null ? p.getName() : "Unknown";
            sb.append("  §e#").append(rank++).append(" §f").append(name)
                    .append(" §8— §c").append(e.getValue()).append(" kills\n");
            if (rank > 5) break;
        }
        return sb.toString().trim();
    }

    public void clear() {
        kills.clear();
        bountyTarget = null;
    }
}