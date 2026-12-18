package com.minecwork.orescanner;

import com.minecwork.orescanner.command.ScannerCommand;
import com.minecwork.orescanner.config.Config;
import com.minecwork.orescanner.item.ScannerItem;
import com.minecwork.orescanner.listener.ScanListener;
import com.minecwork.orescanner.recipe.ScannerRecipe;
import com.minecwork.orescanner.util.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * OreScanner — a clock that reports every ore within a radius when right-clicked.
 *
 * <p>Startup order is deliberate: the bundled config is written out, read back into an immutable
 * {@link Config}, and only then are the item marker, the recipe and the listener installed. A
 * broken config can therefore never leave the plugin half-registered.
 *
 * <p>The config is exposed as one volatile reference rather than through {@code getConfig()} on
 * every read, so a {@code /orescanner reload} swaps the whole snapshot atomically.
 */
public final class OreScannerPlugin extends JavaPlugin {

    private volatile Config config;
    private NamespacedKey recipeKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        List<String> warnings = new ArrayList<>();
        config = Config.load(getConfig(), warnings);
        for (String warning : warnings) {
            getLogger().warning(warning);
        }

        ScannerItem.init(this);

        recipeKey = new NamespacedKey(this, "ore_scanner");
        registerRecipe();

        getServer().getPluginManager().registerEvents(new ScanListener(this), this);

        PluginCommand command = getCommand("orescanner");
        if (command != null) {
            ScannerCommand executor = new ScannerCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().warning("The command 'orescanner' is missing from plugin.yml.");
        }

        getLogger().info("OreScanner enabled: radius " + config.radius()
                + (config.sphere() ? " (sphere)" : " (cube)")
                + ", cooldown " + ScannerItem.formatSeconds(config.cooldownSeconds()) + "s, "
                + config.ores().size() + " ore types.");
    }

    @Override
    public void onDisable() {
        if (recipeKey != null) {
            getServer().removeRecipe(recipeKey);
        }
        getLogger().info("OreScanner disabled.");
    }

    /** Adds the shaped recipe, replacing any previous copy so reloads do not stack duplicates. */
    private void registerRecipe() {
        if (recipeKey == null) {
            return;
        }
        getServer().removeRecipe(recipeKey);
        Recipe recipe = ScannerRecipe.build(recipeKey, config);
        if (!getServer().addRecipe(recipe)) {
            getLogger().warning("Could not register the ore scanner recipe.");
        }
    }

    /** Re-reads config.yml and applies it to the recipe, the item and future scans. */
    public void reloadEverything() {
        reloadConfig();
        List<String> warnings = new ArrayList<>();
        Config fresh = Config.load(getConfig(), warnings);
        for (String warning : warnings) {
            getLogger().warning(warning);
        }
        this.config = fresh;
        registerRecipe();
        getLogger().info("Configuration reloaded.");
    }

    /** The live snapshot. Never null once {@link #onEnable()} has finished. */
    public Config config() {
        return config;
    }

    /**
     * Sends one raw (untranslated) config line to a player, honouring the configured output
     * location. Callers pass {@code &}-notation text and placeholders already substituted.
     */
    public void send(Player player, String rawMessage) {
        String colored = Text.color(rawMessage);
        if (config != null && config.output() == Config.Output.ACTION_BAR) {
            player.sendActionBar(colored);
            return;
        }
        player.sendMessage(colored);
    }

    /** Plain chat line, used where the action bar is wrong (confirmations, errors). */
    public void sendChat(Player player, String legacyMessage) {
        player.sendMessage(Text.color(legacyMessage));
    }
}
