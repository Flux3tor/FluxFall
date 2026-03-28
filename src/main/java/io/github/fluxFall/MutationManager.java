package io.github.fluxFall;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class MutationManager {

    public enum Mutation {
        SPEED(      "⚡ Speed Surge",    "Everyone moves faster. Dodge the lava!",      PotionEffectType.SPEED,        1),
        SLOWNESS(   "🐢 Lead Boots",     "Everyone moves like they're wading in mud.",   PotionEffectType.SLOWNESS,     1),
        JUMP(       "🌀 Bouncy",         "Gravity doesn't like you right now.",          PotionEffectType.JUMP_BOOST,   4),
        RESISTANCE( "🛡 Iron Skin",      "Everyone takes less damage from players.",     PotionEffectType.RESISTANCE,   1),
        WEAKNESS(   "💀 Fragile",        "Everyone hits like a wet noodle.",             PotionEffectType.WEAKNESS,     1),
        REGEN(      "❤ Regeneration",   "Everyone slowly heals. Fights take longer.",   PotionEffectType.REGENERATION, 0),
        FEATHER(    "🪶 Featherweight",  "Gravity is optional.",                         PotionEffectType.SLOW_FALLING, 0),
        STRENGTH(   "💪 Berserker",      "Everyone hits harder. Fights are lethal.",     PotionEffectType.STRENGTH,     1),
        INVISIBILITY("👻 Ghost Mode",    "Everyone is partially invisible. Spooky.",     PotionEffectType.INVISIBILITY, 0);

        public final String name;
        public final String desc;
        public final PotionEffectType effect;
        public final int amp;

        Mutation(String name, String desc, PotionEffectType effect, int amp) {
            this.name = name; this.desc = desc;
            this.effect = effect; this.amp = amp;
        }
    }

    private final Random random = new Random();
    private Mutation current = null;

    public Mutation applyRandom(List<UUID> players) {
        clear(players);
        Mutation[] all = Mutation.values();
        Mutation next;
        do { next = all[random.nextInt(all.length)]; } while (next == current);
        current = next;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.addPotionEffect(new PotionEffect(next.effect, 99999, next.amp, false, false));
        }
        return current;
    }

    public void clear(List<UUID> players) {
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            for (Mutation m : Mutation.values()) p.removePotionEffect(m.effect);
        }
        current = null;
    }

    public Mutation getCurrent() { return current; }
}