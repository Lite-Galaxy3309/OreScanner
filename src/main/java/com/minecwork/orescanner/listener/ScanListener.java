package com.minecwork.orescanner.listener;

import com.minecwork.orescanner.OreScannerPlugin;
import com.minecwork.orescanner.config.Config;
import com.minecwork.orescanner.item.ScannerItem;
import com.minecwork.orescanner.scan.OreScanner;
import com.minecwork.orescanner.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Turns a right-click with the scanner clock into a scan.
 *
 * <p>Three details are easy to get wrong and are handled explicitly:
 *
 * <ul>
 *   <li>Only {@link EquipmentSlot#HAND} is accepted, otherwise the event fires twice per click
 *       (once per hand) and every scan is doubled.</li>
 *   <li>{@code setUseItemInHand(DENY)} stops the vanilla clock from jumping its dial, and
 *       {@code setCancelled(true)} stops the click from reaching the block behind it.</li>
 *   <li>The cooldown is kept in two places: Bukkit's own cooldown overlay, and a map used to print
 *       the remaining seconds. Bukkit clamps item cooldowns to whole ticks, so both share the
 *       {@code cooldownTicks} value from the config.</li>
 * </ul>
 */
public final class ScanListener implements Listener {

    private final OreScannerPlugin plugin;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    public ScanListener(OreScannerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (!ScannerItem.isScanner(item)) {
            return;
        }

        // Whatever happens next, the clock must not act like a clock.
        event.setUseItemInHand(Event.Result.DENY);

        Config config = plugin.config();
        if (config == null) {
            return;
        }

        long now = System.currentTimeMillis();
        Long ready = readyAt.get(player.getUniqueId());
        if (ready != null && now < ready) {
            long millisLeft = ready - now;
            long seconds = Math.max(1L, (millisLeft + 999L) / 1000L);
            plugin.send(player, Text.apply(config.cooldownMessage(),
                    "seconds", String.valueOf(seconds),
                    "cooldown", ScannerItem.formatSeconds(config.cooldownSeconds())));
            return;
        }

        Location eye = player.getEyeLocation();
        OreScanner.Result result = OreScanner.scan(eye, config);
        report(player, eye, result, config);

        if (config.cooldownTicks() > 0) {
            player.setCooldown(Material.CLOCK, (int) Math.min(Integer.MAX_VALUE, config.cooldownTicks()));
            readyAt.put(player.getUniqueId(), now + config.cooldownTicks() * 50L);
            long delay = config.cooldownTicks() + 1L;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled()) {
                    return;
                }
                Player online = plugin.getServer().getPlayer(player.getUniqueId());
                if (online != null && online.isOnline()) {
                    online.sendActionBar(Text.color("&aOre scanner ready."));
                }
            }, delay);
        } else {
            readyAt.remove(player.getUniqueId());
        }
    }

    private void report(Player player, Location center, OreScanner.Result result, Config config) {
        if (config.scanSound() != null) {
            player.playSound(center, config.scanSound(), SoundCategory.PLAYERS, 0.7f, 1.4f);
        }

        if (result.isEmpty()) {
            plugin.send(player, Text.apply(config.noOreMessage(),
                    "radius", String.valueOf(config.radius())));
            return;
        }

        String header = Text.apply(config.resultHeader(),
                "radius", String.valueOf(config.radius()),
                "total", String.valueOf(result.total()));

        List<String> entries = new ArrayList<>(result.counts().size());
        for (Map.Entry<Material, Integer> entry : result.sorted()) {
            entries.add(Text.apply(config.resultEntry(),
                    "material", prettyName(entry.getKey()),
                    "count", String.valueOf(entry.getValue()),
                    "material_key", entry.getKey().getKey().toString()));
        }

        if (config.output() == Config.Output.ACTION_BAR) {
            StringBuilder line = new StringBuilder(header);
            for (String entry : entries) {
                line.append(Text.color(config.resultSeparator())).append(entry);
            }
            plugin.send(player, line.toString());
            return;
        }

        plugin.send(player, header);
        for (String entry : entries) {
            plugin.send(player, entry);
        }
        if (result.truncated()) {
            plugin.send(player, Text.color("&cScan stopped early: the max-blocks limit was reached."));
        }
    }

    /**
     * "DEEPSLATE_DIAMOND_ORE" -> "Deepslate Diamond Ore".
     *
     * <p>Deliberately not the client's translated name: asking the server for a translation key
     * needs a player whose locale may be anything, and a Chinese client would then produce a mixed
     * message. A predictable English name keeps the action bar readable for everyone.
     */
    private static String prettyName(Material material) {
        String[] parts = material.name().toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder(material.name().length());
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
    }
}
