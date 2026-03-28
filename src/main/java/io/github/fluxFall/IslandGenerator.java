package io.github.fluxFall;

import org.bukkit.*;
import org.bukkit.block.Block;

import java.util.*;

public class IslandGenerator {

    private final World world;
    private final int cx, cy, cz, radius;
    private final Random random = new Random();
    private final List<Location> floorBlocks = new ArrayList<>();
    private final List<Location> chestLocations = new ArrayList<>();

    public IslandGenerator(World world, int cx, int cy, int cz, int radius) {
        this.world = world;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.radius = radius;
    }

    public void generate() {
        clearArea();
        generateBase();
        generateTrees();
        generateRaisedPlatforms();
        placeBarrier();
        cacheFloor();
        setupWorld();
    }

    private void clearArea() {
        for (int x = cx - radius - 12; x <= cx + radius + 12; x++)
            for (int y = cy - 15; y <= cy + 35; y++)
                for (int z = cz - radius - 12; z <= cz + radius + 12; z++)
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
    }

    private void generateBase() {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double dist = Math.sqrt(x * x + z * z);
                if (dist > radius) continue;

                double noise = Math.sin(x * 0.3) * Math.cos(z * 0.3) * 2;
                int depth = (int) (8 * (1.0 - dist / radius) + noise);
                depth = Math.max(2, depth);

                for (int y = -depth; y <= 0; y++) {
                    Block b = world.getBlockAt(cx + x, cy + y, cz + z);
                    if (y == 0) {
                        if (dist >= radius - 4) b.setType(Material.GRAVEL, false);
                        else if (dist >= radius - 8) b.setType(Material.COARSE_DIRT, false);
                        else b.setType(Material.GRASS_BLOCK, false);
                    } else if (y >= -3) b.setType(Material.DIRT, false);
                    else if (y >= -depth + 1) b.setType(Material.STONE, false);
                    else b.setType(Material.DEEPSLATE, false);
                }
            }
        }
    }

    private void generateTrees() {
        int[][] spots = {
                {-13, -7}, {13, -7}, {-7, 13}, {7, -13},
                {-10, 10}, {10, -10}, {-16, 2}, {16, -2},
                {2, -16}, {-2, 16}, {-12, -12}, {12, 12},
                {0, -14}, {0, 14}, {-14, 0}, {14, 0}
        };
        for (int[] s : spots) {
            double dist = Math.sqrt(s[0] * s[0] + s[1] * s[1]);
            if (dist <= radius - 5)
                placeTree(cx + s[0], cy + 1, cz + s[1]);
        }
    }

    private void placeTree(int x, int y, int z) {
        int h = 5 + random.nextInt(4);
        for (int i = 0; i < h; i++)
            world.getBlockAt(x, y + i, z).setType(Material.OAK_LOG, false);
        for (int lx = -2; lx <= 2; lx++)
            for (int lz = -2; lz <= 2; lz++)
                for (int ly = h - 2; ly <= h + 2; ly++) {
                    double d = Math.sqrt(lx * lx + lz * lz);
                    if (d <= 2.5) {
                        Block leaf = world.getBlockAt(x + lx, y + ly, z + lz);
                        if (leaf.getType() == Material.AIR)
                            leaf.setType(Material.OAK_LEAVES, false);
                    }
                }
        world.getBlockAt(x, y + h + 1, z).setType(Material.OAK_LEAVES, false);
    }

    private void generateRaisedPlatforms() {
        chestLocations.clear();
        for (int i = 0; i < 8; i++) {
            double angle = (i / 8.0) * 2 * Math.PI;
            int dist = radius - 6;
            int px = cx + (int) (dist * Math.cos(angle));
            int pz = cz + (int) (dist * Math.sin(angle));
            int py = cy + 5;

            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    world.getBlockAt(px + x, py, pz + z).setType(Material.STONE_BRICKS, false);

            for (int y = cy + 1; y < py; y++)
                world.getBlockAt(px, y, pz).setType(Material.STONE_BRICK_WALL, false);

            world.getBlockAt(px, py + 1, pz).setType(Material.CHEST, false);
            chestLocations.add(new Location(world, px, py + 1, pz));
        }

        for (int y = cy + 1; y <= cy + 8; y++)
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++)
                    world.getBlockAt(cx + x, y, cz + z).setType(Material.STONE_BRICKS, false);

        world.getBlockAt(cx, cy + 9, cz).setType(Material.CHEST, false);
        chestLocations.add(new Location(world, cx, cy + 9, cz));
    }

    private void placeBarrier() {
        int wallRadius = radius + 4;
        for (int angle = 0; angle < 360; angle++) {
            double rad = Math.toRadians(angle);
            int x = cx + (int) (wallRadius * Math.cos(rad));
            int z = cz + (int) (wallRadius * Math.sin(rad));
            for (int y = cy - 8; y <= cy + 30; y++)
                world.getBlockAt(x, y, z).setType(Material.BARRIER, false);
        }
        for (int x = -wallRadius; x <= wallRadius; x++)
            for (int z = -wallRadius; z <= wallRadius; z++)
                if (Math.sqrt(x * x + z * z) <= wallRadius)
                    world.getBlockAt(cx + x, cy - 10, cz + z).setType(Material.BARRIER, false);
    }

    private void cacheFloor() {
        floorBlocks.clear();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                if (Math.sqrt(x * x + z * z) > radius) continue;
                Block b = world.getBlockAt(cx + x, cy, cz + z);
                if (b.getType() != Material.AIR && b.getType() != Material.LAVA)
                    floorBlocks.add(b.getLocation());
            }
    }

    private void setupWorld() {
        world.setTime(6000);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.FALL_DAMAGE, true);
        world.setGameRule(GameRule.FIRE_DAMAGE, true);
        world.setStorm(false);
    }

    public Location getRandomSpawn() {
        double angle = random.nextDouble() * 2 * Math.PI;
        double dist = 8 + random.nextDouble() * (radius - 12);
        int x = cx + (int) (dist * Math.cos(angle));
        int z = cz + (int) (dist * Math.sin(angle));
        return new Location(world, x + 0.5, cy + 3, z + 0.5);
    }

    public Location getRandomFloorBlock() {
        if (floorBlocks.isEmpty()) return getCenter();
        return floorBlocks.get(random.nextInt(floorBlocks.size()));
    }

    public void turnBlockToLava(Location loc) {
        Block b = loc.getBlock();
        if (b.getType() != Material.AIR && b.getType() != Material.LAVA
                && b.getType() != Material.BARRIER && b.getType() != Material.CHEST)
            b.setType(Material.LAVA, false);
    }

    public List<Location> getFloorBlocks() { return floorBlocks; }
    public List<Location> getChestLocations() { return chestLocations; }
    public Location getCenter() { return new Location(world, cx + 0.5, cy + 2, cz + 0.5); }
    public World getWorld() { return world; }
    public int getCx() { return cx; }
    public int getCy() { return cy; }
    public int getCz() { return cz; }
    public int getRadius() { return radius; }
}