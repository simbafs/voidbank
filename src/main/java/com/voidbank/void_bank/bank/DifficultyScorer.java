package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.VoidBank;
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

    private static final Map<TagKey<Block>, Double> MINING_LEVEL_SCORES = new LinkedHashMap<>();

    static {
        MINING_LEVEL_SCORES.put(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 1.0);
        MINING_LEVEL_SCORES.put(BlockTags.INCORRECT_FOR_STONE_TOOL, 5.0);
        MINING_LEVEL_SCORES.put(BlockTags.INCORRECT_FOR_IRON_TOOL, 15.0);
        MINING_LEVEL_SCORES.put(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 50.0);
        MINING_LEVEL_SCORES.put(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 200.0);
    }

    private static final Map<Class<?>, Double> PROCESSING_COSTS = new HashMap<>();
    static {
        PROCESSING_COSTS.put(SmeltingRecipe.class, 10.0);
        PROCESSING_COSTS.put(BlastingRecipe.class, 10.0);
        PROCESSING_COSTS.put(SmithingTransformRecipe.class, 50.0);
        PROCESSING_COSTS.put(SmithingTrimRecipe.class, 50.0);
        PROCESSING_COSTS.put(StonecutterRecipe.class, 5.0);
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
            return 50.0;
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

        for (Map.Entry<TagKey<Block>, Double> entry : MINING_LEVEL_SCORES.entrySet()) {
            if (state.is(entry.getKey())) {
                baseScore = entry.getValue();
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

        double processingCost = getProcessingCost(recipe);
        double outputCount = recipe.getResultItem(level.registryAccess()).getCount();
        double perItemCost = (ingredientScore + processingCost) / Math.max(1, outputCount);

        return perItemCost;
    }

    private static double getProcessingCost(Recipe<?> recipe) {
        for (Map.Entry<Class<?>, Double> entry : PROCESSING_COSTS.entrySet()) {
            if (entry.getKey().isInstance(recipe)) {
                return entry.getValue();
            }
        }
        if (recipe instanceof CraftingRecipe) {
            return Math.max(0, (recipe.getIngredients().size() - 1) * 2.0);
        }
        return 20.0;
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
