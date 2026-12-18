package com.minecwork.orescanner.recipe;

import com.minecwork.orescanner.config.Config;
import com.minecwork.orescanner.item.ScannerItem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

/**
 * The scanner's crafting recipe.
 *
 * <pre>
 *   diamond | netherite ingot | diamond
 *   redstone| lodestone       | redstone
 *   diamond | netherite ingot | diamond
 * </pre>
 *
 * <p>{@link #getResult()} is overridden rather than {@code setResult()} because the inherited
 * result field would be a plain clock: the crafting code asks the recipe for its result, so the
 * override is what makes the crafted clock carry the scanner marker.
 */
public final class ScannerRecipe extends ShapedRecipe {

    private final ItemStack result;

    public ScannerRecipe(NamespacedKey key, ItemStack result) {
        super(key, new ItemStack(Material.CLOCK));
        this.result = result;

        shape("DND", "RLR", "DND");
        setIngredient('D', new RecipeChoice.MaterialChoice(Material.DIAMOND));
        setIngredient('N', new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT));
        setIngredient('R', new RecipeChoice.MaterialChoice(Material.REDSTONE));
        setIngredient('L', new RecipeChoice.MaterialChoice(Material.LODESTONE));
    }

    @Override
    public ItemStack getResult() {
        return result.clone();
    }

    /** Rebuilt from the live config so /orescanner reload refreshes name and lore. */
    public static ScannerRecipe build(NamespacedKey key, Config config) {
        return new ScannerRecipe(key, ScannerItem.create(config));
    }
}
