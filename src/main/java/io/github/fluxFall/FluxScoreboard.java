package io.github.fluxFall;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.util.List;
import java.util.UUID;

public class FluxScoreboard {

    private final org.bukkit.scoreboard.ScoreboardManager mgr = Bukkit.getScoreboardManager();

    public void update(List<UUID> alive, int round, String cat, String mut, BountyManager bounty) {
        for (UUID id : alive) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Scoreboard board = mgr.getNewScoreboard();
            Objective obj = board.registerNewObjective("ff", Criteria.DUMMY, "§6§lFLUXFALL");
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);

            int s = 14;
            obj.getScore("§8§m────────────────────").setScore(s--);
            obj.getScore("§ePlayers alive: §f" + alive.size()).setScore(s--);
            obj.getScore("§eRound: §f" + round).setScore(s--);
            obj.getScore("§8§m────────────────────").setScore(s--);
            if (cat != null) obj.getScore("§c☁ " + trim(cat, 18)).setScore(s--);
            if (mut != null) obj.getScore("§b✦ " + trim(mut, 18)).setScore(s--);
            obj.getScore("§8§m────────────────────").setScore(s--);
            obj.getScore("§7Kills: §c" + bounty.getKills(p.getUniqueId())).setScore(s--);
            if (bounty.isBounty(p)) obj.getScore("§6§l★ YOU ARE WANTED ★").setScore(s--);
            obj.getScore("§8§m────────────────────").setScore(s--);
            p.setScoreboard(board);
        }
    }

    public void clear(Player p) { p.setScoreboard(mgr.getNewScoreboard()); }

    private String trim(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}