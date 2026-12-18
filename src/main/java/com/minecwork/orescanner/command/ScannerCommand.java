package com.minecwork.orescanner.command;

import com.minecwork.orescanner.OreScannerPlugin;
import com.minecwork.orescanner.config.Config;
import com.minecwork.orescanner.item.ScannerItem;
import com.minecwork.orescanner.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /orescanner reload|give|info}.
 *
 * <p>{@code give} exists mostly as a safety net: if a future Minecraft version ever changes the
 * recipe shape, an operator still has a way to hand the item out.
 */
public final class ScannerCommand implements CommandExecutor, TabCompleter {

    private static final String PREFIX = "&8[&bOreScanner&8] &r";

    private final OreScannerPlugin plugin;

    public ScannerCommand(OreScannerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            usage(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                if (!sender.hasPermission("orescanner.admin")) {
                    noPermission(sender);
                    return true;
                }
                plugin.reloadEverything();
                sender.sendMessage(Text.color(PREFIX + "&aConfiguration reloaded."));
            }
            case "give" -> {
                if (!sender.hasPermission("orescanner.admin")) {
                    noPermission(sender);
                    return true;
                }
                Player target;
                if (args.length >= 2) {
                    target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage(Text.color(PREFIX + "&cPlayer &e" + args[1] + " &cis not online."));
                        return true;
                    }
                } else if (sender instanceof Player self) {
                    target = self;
                } else {
                    sender.sendMessage(Text.color(PREFIX + "&cFrom the console, use: /" + label + " give <player>"));
                    return true;
                }
                ItemStack scanner = ScannerItem.create(plugin.config());
                Map<Integer, ItemStack> leftover = target.getInventory().addItem(scanner);
                for (ItemStack drop : leftover.values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), drop);
                }
                sender.sendMessage(Text.color(PREFIX + "&aGave an ore scanner to &e" + target.getName() + "&a."));
                if (!target.equals(sender)) {
                    target.sendMessage(Text.color(PREFIX + "&aYou received an ore scanner."));
                }
            }
            case "info" -> {
                Config config = plugin.config();
                sender.sendMessage(Text.color(PREFIX + "&7radius &e" + config.radius()
                        + " &7(" + (config.sphere() ? "sphere" : "cube") + ")"));
                sender.sendMessage(Text.color(PREFIX + "&7cooldown &e"
                        + ScannerItem.formatSeconds(config.cooldownSeconds()) + "s"
                        + " &7| output &e" + config.output().name().toLowerCase(Locale.ROOT)
                        + " &7| ores &e" + config.ores().size()));
                sender.sendMessage(Text.color(PREFIX + "&7max-blocks &e" + config.maxBlocks()));
            }
            default -> usage(sender, label);
        }
        return true;
    }

    private void usage(CommandSender sender, String label) {
        sender.sendMessage(Text.color(PREFIX + "&7/" + label + " &freload &7- re-read config.yml"));
        sender.sendMessage(Text.color(PREFIX + "&7/" + label + " &fgive [player] &7- hand out the scanner"));
        sender.sendMessage(Text.color(PREFIX + "&7/" + label + " &finfo &7- show the active settings"));
    }

    private void noPermission(CommandSender sender) {
        sender.sendMessage(Text.color(PREFIX + "&cYou do not have permission for that."));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("reload", "give", "info"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filter(names, args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(option);
            }
        }
        return out;
    }
}
