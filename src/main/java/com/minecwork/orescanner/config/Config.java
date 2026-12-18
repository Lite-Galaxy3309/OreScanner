package com.minecwork.orescanner.config;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Immutable snapshot of config.yml.
 *
 * <p>Everything the plugin reads lives here, so a scan never touches the live {@link
 * FileConfiguration} and a {@code /orescanner reload} mid-scan cannot produce a half-applied
 * configuration. Invalid values fall back to the built-in default and are reported through
 * {@link #warnings()} instead of throwing while the server is starting.
 */
public final class Config {

    /** Where a scan result is printed. */
    public enum Output {
        CHAT,
        ACTION_BAR
    }

    private final int radius;
    private final boolean sphere;
    private final int maxBlocks;
    private final long cooldownTicks;
    private final double cooldownSeconds;
    private final Sound scanSound;
    private final Output output;
    private final Set<Material> ores;
    private final List<String> warnings;

    private final String cooldownMessage;
    private final String noOreMessage;
    private final String resultHeader;
    private final String resultEntry;
    private final String resultSeparator;
    private final String itemName;
    private final List<String> itemLore;

    private Config(int radius, boolean sphere, int maxBlocks, long cooldownTicks, double cooldownSeconds,
                   Sound scanSound, Output output, Set<Material> ores, List<String> warnings,
                   String cooldownMessage, String noOreMessage, String resultHeader, String resultEntry,
                   String resultSeparator, String itemName, List<String> itemLore) {
        this.radius = radius;
        this.sphere = sphere;
        this.maxBlocks = maxBlocks;
        this.cooldownTicks = cooldownTicks;
        this.cooldownSeconds = cooldownSeconds;
        this.scanSound = scanSound;
        this.output = output;
        this.ores = ores;
        this.warnings = warnings;
        this.cooldownMessage = cooldownMessage;
        this.noOreMessage = noOreMessage;
        this.resultHeader = resultHeader;
        this.resultEntry = resultEntry;
        this.resultSeparator = resultSeparator;
        this.itemName = itemName;
        this.itemLore = itemLore;
    }

    public static Config load(FileConfiguration cfg, List<String> warnings) {
        int radius = Math.max(1, Math.min(64, cfg.getInt("radius", 10)));

        boolean sphere = cfg.getBoolean("sphere", true);

        int maxBlocks = Math.max(1, cfg.getInt("max-blocks", 60000));
        long needed = sphere
                ? (long) (4.0 / 3.0 * Math.PI * radius * radius * radius * 1.2) + 64
                : (long) Math.pow(2L * radius + 1, 3);
        if (maxBlocks < needed) {
            warnings.add("max-blocks (" + maxBlocks + ") is smaller than a radius " + radius + " scan ("
                    + needed + "); scans will be truncated. Raise max-blocks to " + needed + ".");
        }

        double cooldownSeconds = Math.max(0.0, cfg.getDouble("cooldown-seconds", 3.0));
        long cooldownTicks = Math.round(cooldownSeconds * 20.0);

        Sound sound = null;
        String soundName = cfg.getString("scan-sound", "BLOCK_BEACON_ACTIVATE");
        if (soundName != null && !soundName.isBlank()) {
            try {
                sound = Sound.valueOf(soundName.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                warnings.add("scan-sound '" + soundName + "' is not a known sound; no sound will play.");
            }
        }

        Output output = Output.CHAT;
        String outputName = cfg.getString("output", "CHAT");
        if (outputName != null && outputName.trim().equalsIgnoreCase("ACTION_BAR")) {
            output = Output.ACTION_BAR;
        }

        Set<Material> ores = EnumSet.noneOf(Material.class);
        for (String raw : cfg.getStringList("ores")) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            Material material = Material.matchMaterial(raw.trim().toUpperCase(Locale.ROOT));
            if (material == null || !material.isBlock()) {
                warnings.add("ores entry '" + raw + "' is not a placeable block; ignored.");
                continue;
            }
            ores.add(material);
        }
        if (ores.isEmpty()) {
            warnings.add("the ores list is empty; every scan will report nothing.");
        }

        return new Config(
                radius, sphere, maxBlocks, cooldownTicks, cooldownSeconds, sound, output,
                Collections.unmodifiableSet(ores), List.copyOf(warnings),
                cfg.getString("cooldown-message", "&cOre scanner is still recharging: &e%seconds%s"),
                cfg.getString("no-ore-message", "&7No ores found within &e%radius% &7blocks."),
                cfg.getString("result-header", "&bOre scan &7(&e%radius% blocks&7) &f- &e%total% &7ore blocks"),
                cfg.getString("result-entry", "&8> &f%material% &7x&e%count%"),
                cfg.getString("result-separator", " &7| "),
                cfg.getString("item-name", "&b&lOre Scanner"),
                List.copyOf(cfg.getStringList("item-lore")));
    }

    public int radius() {
        return radius;
    }

    public boolean sphere() {
        return sphere;
    }

    public int maxBlocks() {
        return maxBlocks;
    }

    public long cooldownTicks() {
        return cooldownTicks;
    }

    public double cooldownSeconds() {
        return cooldownSeconds;
    }

    public Sound scanSound() {
        return scanSound;
    }

    public Output output() {
        return output;
    }

    public Set<Material> ores() {
        return ores;
    }

    public List<String> warnings() {
        return warnings;
    }

    public String cooldownMessage() {
        return cooldownMessage;
    }

    public String noOreMessage() {
        return noOreMessage;
    }

    public String resultHeader() {
        return resultHeader;
    }

    public String resultEntry() {
        return resultEntry;
    }

    public String resultSeparator() {
        return resultSeparator;
    }

    public String itemName() {
        return itemName;
    }

    public List<String> itemLore() {
        return itemLore;
    }
}
