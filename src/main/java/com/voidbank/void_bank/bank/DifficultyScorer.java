package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.data.IVoidBankConfig;
import com.voidbank.void_bank.VoidBankPlatform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Calculates Difficulty Score (DS) for items using graph traversal
 * with 3-color marking for cycle detection.
 */
public class DifficultyScorer {
    private static final org.slf4j.Logger LOG = VoidBank.LOGGER;
    private static final Map<ResourceLocation, Double> scoreCache = new ConcurrentHashMap<>();

    private static Double miningScore(TagKey<Block> tag) {
        var cfg = VoidBankPlatform.getConfig();
        if (tag == BlockTags.INCORRECT_FOR_WOODEN_TOOL) return cfg.getDsWood();
        if (tag == BlockTags.INCORRECT_FOR_STONE_TOOL) return cfg.getDsStone();
        if (tag == BlockTags.INCORRECT_FOR_IRON_TOOL) return cfg.getDsIron();
        if (tag == BlockTags.INCORRECT_FOR_DIAMOND_TOOL) return cfg.getDsDiamond();
        if (tag == BlockTags.INCORRECT_FOR_NETHERITE_TOOL) return cfg.getDsNetherite();
        return null;
    }

    private static double processingCost(Recipe<?> recipe) {
        var cfg = VoidBankPlatform.getConfig();
        if (recipe instanceof SmeltingRecipe || recipe instanceof BlastingRecipe) return cfg.getDsSmeltCost();
        if (recipe instanceof SmithingTransformRecipe || recipe instanceof SmithingTrimRecipe) return cfg.getDsSmithCost();
        if (recipe instanceof StonecutterRecipe) return cfg.getDsCutCost();
        if (recipe instanceof CraftingRecipe) return Math.max(0, (recipe.getIngredients().size() - 1) * cfg.getDsCraftMult());
        return cfg.getDsDefault();
    }

    public static double calculateDS(Level level, ItemStack stack) {
        if (stack.isEmpty()) return Double.POSITIVE_INFINITY;

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Double cached = scoreCache.get(itemId);
        if (cached != null) {
            LOG.debug("[DS] cache hit: {} = {}", itemId, cached);
            return cached;
        }

        long start = System.currentTimeMillis();
        LOG.debug("[DS] computing: {} (stack size={})", itemId, stack.getCount());

        double score = calculateDSInternal(level, stack, new HashSet<>());
        scoreCache.put(itemId, score);

        long elapsed = System.currentTimeMillis() - start;
        LOG.debug("[DS] result: {} = {} ({}ms)", itemId, String.format("%.1f", score), elapsed);
        return score;
    }

    private static double calculateDSInternal(Level level, ItemStack stack, Set<ResourceLocation> visiting) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());

        Double cached = scoreCache.get(itemId);
        if (cached != null) return cached;

        if (visiting.contains(itemId)) {
            LOG.debug("[DS] cycle detected at: {}", itemId);
            return VoidBankPlatform.getConfig().getDsCycle();
        }

        visiting.add(itemId);

        double score;
        RecipeHolder<?> bestRecipe = findBestRecipe(level, stack);

        if (bestRecipe != null) {
            score = calculateRecipeDS(level, bestRecipe, visiting);
        } else {
            score = calculateBaseScore(level, stack);
        }

        visiting.remove(itemId);
        return score;
    }

    private static double calculateBaseScore(Level level, ItemStack stack) {
        Item item = stack.getItem();
        Block block = Block.byItem(item);

        if (block == null || block.defaultBlockState().isAir()) {
            return 1.0;
        }

        BlockState state = block.defaultBlockState();
        double baseScore = 1.0;

        for (TagKey<Block> tag : List.of(BlockTags.INCORRECT_FOR_WOODEN_TOOL,
                BlockTags.INCORRECT_FOR_STONE_TOOL, BlockTags.INCORRECT_FOR_IRON_TOOL,
                BlockTags.INCORRECT_FOR_DIAMOND_TOOL, BlockTags.INCORRECT_FOR_NETHERITE_TOOL)) {
            if (state.is(tag)) {
                Double s = miningScore(tag);
                if (s != null) baseScore = s;
            }
        }

        return baseScore;
    }

    private static double calculateRecipeDS(Level level, RecipeHolder<?> holder, Set<ResourceLocation> visiting) {
        Recipe<?> recipe = holder.value();
        double ingredientScore = 0.0;

        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] matching = ingredient.getItems();
            if (matching.length > 0) {
                double minScore = Double.POSITIVE_INFINITY;
                for (ItemStack match : matching) {
                    if (match.isEmpty()) continue;
                    double ingredientDS = calculateDSInternal(level, match, visiting);
                    if (ingredientDS < minScore) {
                        minScore = ingredientDS;
                    }
                }
                if (minScore < Double.POSITIVE_INFINITY) {
                    ingredientScore += minScore;
                }
            }
        }

        double processingCost = processingCost(recipe);
        double outputCount = recipe.getResultItem(level.registryAccess()).getCount();
        double perItemCost = (ingredientScore + processingCost) / Math.max(1, outputCount);

        return perItemCost;
    }

    private static RecipeHolder<?> findBestRecipe(Level level, ItemStack stack) {
        RecipeManager rm = level.getRecipeManager();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());

        // Search each recipe type for a recipe that produces this item
        List<RecipeType<?>> recipeTypes = List.of(
                RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING,
                RecipeType.SMOKING, RecipeType.STONECUTTING, RecipeType.SMITHING,
                RecipeType.CAMPFIRE_COOKING
        );

        for (RecipeType<?> type : recipeTypes) {
            RecipeHolder<?> found = findIn(rm.getAllRecipesFor((RecipeType) type), level, itemId);
            if (found != null) {
                LOG.debug("[DS] found recipe for {} in type {}", itemId, type);
                return found;
            }
        }
        LOG.debug("[DS] no recipe found for {} (base material)", itemId);
        return null;
    }

    private static <T extends Recipe<?>> RecipeHolder<?> findIn(Collection<RecipeHolder<T>> holders,
                                                                  Level level, ResourceLocation targetId) {
        for (RecipeHolder<T> holder : holders) {
            ItemStack result = holder.value().getResultItem(level.registryAccess());
            if (!result.isEmpty()) {
                ResourceLocation resultId = BuiltInRegistries.ITEM.getKey(result.getItem());
                if (resultId.equals(targetId)) {
                    return holder;
                }
            }
        }
        return null;
    }

    public static void clearCache() {
        scoreCache.clear();
    }
}
