/*
 * Copyright (c) 2026 balugaq
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.balugaq.rebaremc.core.mappers;

import com.balugaq.rebaremc.core.collector.IMappingCollector;
import com.balugaq.rebaremc.core.stack.EmcStack;
import com.balugaq.rebaremc.core.stack.FakeEmcStack;
import com.balugaq.rebaremc.core.stack.ItemStackKey;
import com.balugaq.rebaremc.utils.Debug;
import io.github.pylonmc.rebar.recipe.RecipeType;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 把 Paper 已注册的配方翻译成 EMC 转换关系（图的边）。
 * 支持：有序/无序合成、熔炼/高炉/烟熏/营火（CookingRecipe）、切石、锻造（SmithingTransform）。
 * 多选一材料（标签/精确候选）用虚拟节点承载，其价值 = 候选中的最小值。
 *
 * @author balugaq
 */
public class CraftingMapper implements IEmcMapper {

    // 候选集合相同的虚拟节点共用同一个转换组
    private final Set<String> seenFakeGroups = new HashSet<>();
    private final List<String> skippedDetails = new ArrayList<>();
    private final List<String> unhandledDetails = new ArrayList<>();
    private int mappedRecipes;
    private int skippedRecipes;
    private int unhandledRecipes;

    @Override
    public String getName() {
        return "CraftingMapper";
    }

    public int getMappedRecipes() {
        return mappedRecipes;
    }

    public int getSkippedRecipes() {
        return skippedRecipes;
    }

    public int getUnhandledRecipes() {
        return unhandledRecipes;
    }

    /**
     * 处理时抛异常的配方明细（配方键 + 异常信息）。
     */
    public List<String> getSkippedDetails() {
        return Collections.unmodifiableList(skippedDetails);
    }

    /**
     * 不支持的配方/材料选择明细（配方键 + 原因）。
     */
    public List<String> getUnhandledDetails() {
        return Collections.unmodifiableList(unhandledDetails);
    }

    @Override
    public void addMappings(IMappingCollector<EmcStack, Long> mapper) {
        mappedRecipes = 0;
        skippedRecipes = 0;
        unhandledRecipes = 0;
        seenFakeGroups.clear();
        skippedDetails.clear();
        unhandledDetails.clear();
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            // Rebar 为配置化配方另注册一份用 base 材质占位的 dummy 配方，按其推导会把 Rebar 物品错算成原版材质
            if (RecipeType.isDummyRecipe(recipe)) {
                continue;
            }
            String failure;
            try {
                failure = process(recipe, mapper);
            } catch (Exception e) {
                skippedRecipes++;
                skippedDetails.add(describeRecipe(recipe) + ": " + e);
                Debug.warning("Failed to map recipe " + recipe + ": " + e);
                continue;
            }
            if (failure == null) {
                mappedRecipes++;
            } else {
                unhandledRecipes++;
                unhandledDetails.add(describeRecipe(recipe) + ": " + failure);
            }
        }
        Debug.info("CraftingMapper: mapped=" + mappedRecipes + ", skipped=" + skippedRecipes + ", unhandled=" + unhandledRecipes);
    }

    /**
     * 翻译一条配方；成功返回 null，跳过则返回原因。
     */
    private @Nullable String process(Recipe recipe, IMappingCollector<EmcStack, Long> mapper) {
        ItemStack result = recipe.getResult();
        if (result == null || result.isEmpty()) {
            return "empty result";
        }
        ItemStackKey output = ItemStackKey.of(result);
        if (output == null) {
            return "unresolvable result";
        }
        int outnumber = result.getAmount();
        if (outnumber <= 0) {
            return "invalid result amount";
        }
        List<RecipeChoice> choices = collectChoices(recipe);
        if (choices == null) {
            return "unsupported recipe type " + recipe.getClass().getSimpleName();
        }
        Map<EmcStack, Integer> ingredients = new LinkedHashMap<>();
        for (RecipeChoice choice : choices) {
            if (choice == null) {
                return "empty ingredient choice";
            }
            if (!addChoice(choice, ingredients, mapper)) {
                return "unsupported ingredient choice " + choice.getClass().getSimpleName();
            }
        }
        mapper.addConversion(outnumber, output, ingredients);
        return null;
    }

    private static String describeRecipe(Recipe recipe) {
        try {
            if (recipe instanceof Keyed keyed) {
                return keyed.getKey().toString();
            }
        } catch (Exception ignored) {
            // 某些插件配方在 getKey() 时抛异常，退回类名即可
        }
        return recipe.getClass().getSimpleName();
    }

    /**
     * 取出配方的材料槽位；不认识的配方类型返回 null（跳过）。
     */
    private static @Nullable List<RecipeChoice> collectChoices(Recipe recipe) {
        if (recipe instanceof ShapedRecipe shaped) {
            List<RecipeChoice> choices = new ArrayList<>();
            Map<Character, RecipeChoice> choiceMap = shaped.getChoiceMap();
            for (String row : shaped.getShape()) {
                for (int i = 0; i < row.length(); i++) {
                    char c = row.charAt(i);
                    if (c == ' ') {
                        continue;
                    }
                    RecipeChoice choice = choiceMap.get(c);
                    // Paper 26.3 生成整形配方时为空格子保留占位字母但不建立映射，跳过即可
                    if (choice == null) {
                        continue;
                    }
                    choices.add(choice);
                }
            }
            return choices;
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            return shapeless.getChoiceList();
        } else if (recipe instanceof CookingRecipe<?> cooking) {
            RecipeChoice choice = cooking.getInputChoice();
            return choice == null ? null : Collections.singletonList(choice);
        } else if (recipe instanceof StonecuttingRecipe stonecutting) {
            RecipeChoice choice = stonecutting.getInputChoice();
            return choice == null ? null : Collections.singletonList(choice);
        } else if (recipe instanceof SmithingTransformRecipe smithing) {
            List<RecipeChoice> choices = new ArrayList<>(3);
            choices.add(smithing.getTemplate());
            choices.add(smithing.getBase());
            choices.add(smithing.getAddition());
            return choices;
        }
        return null;
    }

    private boolean addChoice(@Nullable RecipeChoice choice, Map<EmcStack, Integer> ingredients, IMappingCollector<EmcStack, Long> mapper) {
        if (choice == null) {
            return false;
        }
        List<EmcStack> candidates = candidatesOf(choice);
        if (candidates.isEmpty()) {
            return false;
        }
        // 去重并排序，保证同一候选集合得到同一个虚拟节点
        List<EmcStack> distinct = candidates.stream().distinct().sorted(Comparator.comparing(EmcStack::describe)).toList();
        if (distinct.size() == 1) {
            mergeIngredient(ingredients, distinct.getFirst());
            return true;
        }
        FakeEmcStack dummy = new FakeEmcStack(distinct.stream().map(EmcStack::describe).collect(Collectors.joining(",")));
        if (seenFakeGroups.add(dummy.key())) {
            for (EmcStack candidate : distinct) {
                Map<EmcStack, Integer> fakeIngredients = new HashMap<>();
                fakeIngredients.put(candidate, 1);
                // 虚拟节点的价值 = 所有候选中的最小值
                mapper.addConversion(1, dummy, fakeIngredients);
            }
        }
        mergeIngredient(ingredients, dummy);
        return true;
    }

    private static List<EmcStack> candidatesOf(RecipeChoice choice) {
        List<EmcStack> candidates = new ArrayList<>();
        if (choice instanceof RecipeChoice.MaterialChoice materialChoice) {
            for (Material material : materialChoice.getChoices()) {
                if (material == null || material.isAir() || !material.isItem()) {
                    continue;
                }
                candidates.add(ItemStackKey.of(material));
            }
        } else if (choice instanceof RecipeChoice.ExactChoice exactChoice) {
            for (ItemStack stack : exactChoice.getChoices()) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                ItemStackKey key = ItemStackKey.of(stack);
                if (key != null) {
                    candidates.add(key);
                }
            }
        }
        // 其余实现（空候选 / Paper 内部 PredicateRecipeChoice 等）没有可枚举的候选表，跳过该配方
        return candidates;
    }

    private static void mergeIngredient(Map<EmcStack, Integer> ingredients, EmcStack stack) {
        ingredients.merge(stack, 1, Integer::sum);
        // 容器回收物（桶、瓶等）以 -1 计入材料成本，对应 ProjectE addIngredient 的负数量处理
        if (stack instanceof ItemStackKey key) {
            Material remaining = key.getMaterial().getCraftingRemainingItem();
            if (remaining != null && !remaining.isAir()) {
                ingredients.merge(ItemStackKey.of(remaining), -1, Integer::sum);
            }
        }
    }
}
