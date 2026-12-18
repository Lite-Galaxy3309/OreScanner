package com.minecwork.orescanner.item;

import com.minecwork.orescanner.config.Config;
import com.minecwork.orescanner.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/**
 * The clock the whole plugin is built around.
 *
 * <p>The item is identified by a {@link PersistentDataContainer} byte, never by its display name,
 * so renaming it on an anvil or translating the client cannot turn it into a plain clock. The
 * stack size stays at 64 because Paper caps a stack at the material's own maximum; a "1 per item"
 * limit would have to be faked with logic that breaks on shulker boxes and chests.
 */
public final class ScannerItem {

    private static NamespacedKey markerKey;

    private ScannerItem() {
    }

    /** Must run once, before any item is created or inspected. */
    public static void init(Plugin plugin) {
        markerKey = new NamespacedKey(plugin, "ore_scanner");
    }

    /** True when the stack is an ore scanner, including one that was renamed or repaired. */
    public static boolean isScanner(ItemStack stack) {
        if (stack == null || stack.getType() != Material.CLOCK || !stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return markerKey != null && pdc.has(markerKey, PersistentDataType.BYTE);
    }

    /** A fresh scanner item, described by the current config. */
    public static ItemStack create(Config config) {
        ItemStack stack = new ItemStack(Material.CLOCK);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        prepareMeta(meta, config);
        stack.setItemMeta(meta);
        return stack;
    }

    /**
     * Writes name, lore and marker onto existing meta. Shared with the crafting result so every
     * scanner that reaches a player looks identical.
     */
    public static void prepareMeta(ItemMeta meta, Config config) {
        meta.setDisplayName(Text.color(Text.apply(config.itemName(), "radius", String.valueOf(config.radius()))));

        List<String> lore = new ArrayList<>(config.itemLore().size());
        for (String line : config.itemLore()) {
            lore.add(Text.color(Text.apply(line,
                    "radius", String.valueOf(config.radius()),
                    "cooldown", formatSeconds(config.cooldownSeconds()))));
        }
        meta.setLore(lore);

        // Hides the vanilla "enchantment glint" tooltip noise while keeping the tooltip clean.
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);

        if (markerKey != null) {
            meta.getPersistentDataContainer().set(markerKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    /** Trims a trailing {@code .0} so "3 seconds" does not read as "3.0 seconds". */
    public static String formatSeconds(double seconds) {
        if (seconds == Math.floor(seconds) && !Double.isInfinite(seconds)) {
            return String.valueOf((long) seconds);
        }
        return String.format(java.util.Locale.ROOT, "%.1f", seconds);
    }
}
