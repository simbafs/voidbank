package com.voidbank.void_bank.bank;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SurvivalDetector {
    private static final Map<ResourceLocation, Boolean> obtainabilityCache = new ConcurrentHashMap<>();
    private static Set<ResourceLocation> allRecipeOutputs;
    private static volatile boolean recipeCacheBuilt = false;

    private static final Set<ResourceLocation> KNOWN_OBTAINABLE = new HashSet<>();

    static {
        String[] knownIds = {
                "minecraft:diamond", "minecraft:emerald", "minecraft:coal",
                "minecraft:redstone", "minecraft:lapis_lazuli", "minecraft:raw_iron",
                "minecraft:raw_gold", "minecraft:raw_copper", "minecraft:iron_ingot",
                "minecraft:gold_ingot", "minecraft:copper_ingot", "minecraft:netherite_scrap",
                "minecraft:netherite_ingot", "minecraft:diamond_sword", "minecraft:diamond_pickaxe",
                "minecraft:diamond_axe", "minecraft:diamond_shovel", "minecraft:diamond_hoe",
                "minecraft:diamond_helmet", "minecraft:diamond_chestplate", "minecraft:diamond_leggings",
                "minecraft:diamond_boots", "minecraft:iron_sword", "minecraft:iron_pickaxe",
                "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:iron_hoe",
                "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings",
                "minecraft:iron_boots", "minecraft:golden_sword", "minecraft:golden_pickaxe",
                "minecraft:golden_axe", "minecraft:golden_shovel", "minecraft:golden_hoe",
                "minecraft:golden_helmet", "minecraft:golden_chestplate", "minecraft:golden_leggings",
                "minecraft:golden_boots", "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate",
                "minecraft:chainmail_leggings", "minecraft:chainmail_boots",
                "minecraft:leather_helmet", "minecraft:leather_chestplate", "minecraft:leather_leggings",
                "minecraft:leather_boots", "minecraft:bow", "minecraft:arrow", "minecraft:crossbow",
                "minecraft:trident", "minecraft:fishing_rod", "minecraft:flint_and_steel",
                "minecraft:shears", "minecraft:shield", "minecraft:saddle", "minecraft:name_tag",
                "minecraft:lead", "minecraft:music_disc_11", "minecraft:music_disc_13",
                "minecraft:music_disc_5", "minecraft:music_disc_blocks", "minecraft:music_disc_cat",
                "minecraft:music_disc_chirp", "minecraft:music_disc_creator", "minecraft:music_disc_creator_music_box",
                "minecraft:music_disc_far", "minecraft:music_disc_mall", "minecraft:music_disc_mellohi",
                "minecraft:music_disc_otherside", "minecraft:music_disc_pigstep", "minecraft:music_disc_precipice",
                "minecraft:music_disc_relic", "minecraft:music_disc_stal", "minecraft:music_disc_strad",
                "minecraft:music_disc_wait", "minecraft:music_disc_ward",
                "minecraft:rotten_flesh", "minecraft:bone", "minecraft:string",
                "minecraft:spider_eye", "minecraft:gunpowder", "minecraft:ender_pearl",
                "minecraft:blaze_rod", "minecraft:ghast_tear", "minecraft:slime_ball",
                "minecraft:prismarine_shard", "minecraft:prismarine_crystals",
                "minecraft:shulker_shell", "minecraft:phantom_membrane", "minecraft:turtle_scute",
                "minecraft:nautilus_shell", "minecraft:heart_of_the_sea",
                "minecraft:totem_of_undying", "minecraft:elytra", "minecraft:dragon_egg",
                "minecraft:dragon_head", "minecraft:dragon_breath",
                "minecraft:nether_star", "minecraft:wither_skeleton_skull",
                "minecraft:enchanting_table", "minecraft:end_crystal",
                "minecraft:enchanted_golden_apple", "minecraft:golden_apple",
                "minecraft:carrot_on_a_stick", "minecraft:warped_fungus_on_a_stick",
        };
        for (String id : knownIds) {
            KNOWN_OBTAINABLE.add(ResourceLocation.parse(id));
        }
    }

    private static synchronized void buildRecipeCache(Level level) {
        if (recipeCacheBuilt) return;

        allRecipeOutputs = new HashSet<>();
        RecipeManager rm = level.getRecipeManager();

        // Iterate known recipe types using properly typed getAllRecipesFor
        collectOutputs(rm.getAllRecipesFor(RecipeType.CRAFTING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.SMELTING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.BLASTING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.SMOKING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.STONECUTTING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.SMITHING), level, allRecipeOutputs);
        collectOutputs(rm.getAllRecipesFor(RecipeType.CAMPFIRE_COOKING), level, allRecipeOutputs);

        allRecipeOutputs.addAll(KNOWN_OBTAINABLE);

        recipeCacheBuilt = true;
    }

    private static <T extends Recipe<?>> void collectOutputs(Collection<RecipeHolder<T>> holders,
                                                               Level level, Set<ResourceLocation> outputs) {
        for (RecipeHolder<T> holder : holders) {
            ItemStack result = holder.value().getResultItem(level.registryAccess());
            if (!result.isEmpty()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(result.getItem());
                outputs.add(id);
            }
        }
    }

    public static boolean isObtainableInSurvival(Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);

        Boolean cached = obtainabilityCache.get(itemId);
        if (cached != null) return cached;

        buildRecipeCache(level);

        boolean isBlock = !Block.byItem(item).defaultBlockState().isAir();
        boolean hasRecipe = allRecipeOutputs != null && allRecipeOutputs.contains(itemId);
        boolean knownObtainable = KNOWN_OBTAINABLE.contains(itemId);
        boolean obtainable = hasRecipe || knownObtainable || isBlock;

        obtainabilityCache.put(itemId, obtainable);
        return obtainable;
    }

    public static boolean isObtainableInSurvivalStatic(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        Boolean cached = obtainabilityCache.get(itemId);
        return cached != null && cached;
    }

    public static void clearCaches() {
        obtainabilityCache.clear();
        allRecipeOutputs = null;
        recipeCacheBuilt = false;
    }
}
