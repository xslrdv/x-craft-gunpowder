package com.xslrdv.xcraftgunpowder.mixin;

import com.xslrdv.xcraftgunpowder.recipe.PickaxeCraftingRecipe;
import com.xslrdv.xcraftgunpowder.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin<I extends RecipeInput, R extends Recipe<I>> {

    @Shadow @Final protected Inventory inventory;
    @Shadow @Final private List<Slot> inputGridSlots;
    @Shadow @Final private boolean useMaxItems;
    @Shadow @Final private int gridWidth;
    @Shadow @Final private int gridHeight;
    @Shadow @Final private ServerPlaceRecipe.CraftingMenuAccess<R> menu;

    @Shadow protected abstract void clearGrid();
    @Shadow protected abstract int moveItemToGrid(Slot targetSlot, Holder<Item> item, int amount);

    @Inject(method = "placeRecipe(Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/world/entity/player/StackedItemContents;)V",
            at = @At("HEAD"), cancellable = true)
    private void xcraftgunpowder$handlePickaxeRecipe(
            RecipeHolder<R> recipe,
            StackedItemContents availableItems,
            CallbackInfo ci
    ) {
        if (!(recipe.value() instanceof PickaxeCraftingRecipe)) {
            return;
        }

        // Получаем 1 набор ингредиентов (проверяем, что рецепт вообще можно скрафтить хотя бы 1 раз)
        List<Holder<Item>> itemsUsedPerIngredient = new ArrayList<>();
        if (!availableItems.canCraft(recipe.value(), 1, itemsUsedPerIngredient::add)) {
            return;
        }

        boolean recipeMatchesPlaced = this.menu.recipeMatches(recipe);

        // Определяем, сколько предметов хотим положить для ОБЫЧНЫХ (не-инструментальных) слотов
        int targetConsumableAmount;
        if (this.useMaxItems) {
            targetConsumableAmount = xcraftgunpowder$calcMaxConsumable(itemsUsedPerIngredient);
        } else if (recipeMatchesPlaced) {
            int smallest = Integer.MAX_VALUE;
            for (Slot slot : this.inputGridSlots) {
                ItemStack stack = slot.getItem();
                if (!stack.isEmpty() && !xcraftgunpowder$isTool(stack)) {
                    smallest = Math.min(smallest, stack.getCount());
                }
            }
            targetConsumableAmount = (smallest == Integer.MAX_VALUE) ? 1 : smallest + 1;
        } else {
            targetConsumableAmount = 1;
        }

        // Ограничиваем количеством доступных предметов в инвентаре и сетке
        int maxAvailable = xcraftgunpowder$calcMaxConsumable(itemsUsedPerIngredient);
        int finalAmount = Math.min(targetConsumableAmount, maxAvailable);
        if (finalAmount <= 0) {
            return;
        }

        // Если сетка уже совпадает, а увеличить количество некуда — ничего не делаем
        if (recipeMatchesPlaced && !this.useMaxItems && finalAmount < targetConsumableAmount) {
            return;
        }

        this.clearGrid();

        PlaceRecipeHelper.placeRecipe(
                this.gridWidth,
                this.gridHeight,
                recipe.value(),
                recipe.value().placementInfo().slotsToIngredientIndex(),
                (ingredientIndex, gridIndex, gridXPos, gridYPos) -> {
                    if (ingredientIndex != -1) {
                        Slot targetGridSlot = this.inputGridSlots.get(gridIndex);
                        Holder<Item> itemUsed = itemsUsedPerIngredient.get(ingredientIndex);
                        boolean isTool = xcraftgunpowder$isTool(new ItemStack(itemUsed));
                        int remainingCount = isTool ? 1 : finalAmount;

                        while (remainingCount > 0) {
                            remainingCount = this.moveItemToGrid(targetGridSlot, itemUsed, remainingCount);
                            if (remainingCount == -1) {
                                return;
                            }
                        }
                    }
                }
        );

        ci.cancel();
    }

    @Unique
    private boolean xcraftgunpowder$isTool(ItemStack stack) {
        return stack.is(ModTags.PICKAXE_TOOLS) || stack.is(ModTags.SHOVEL_TOOLS);
    }

    @Unique
    private int xcraftgunpowder$calcMaxConsumable(List<Holder<Item>> itemsUsed) {
        int minMax = 64;
        boolean found = false;

        for (Holder<Item> holder : itemsUsed) {
            ItemStack sample = new ItemStack(holder);
            if (xcraftgunpowder$isTool(sample)) {
                continue;
            }
            found = true;
            int totalInInv = 0;
            for (int i = 0; i < this.inventory.getContainerSize(); i++) {
                ItemStack invStack = this.inventory.getItem(i);
                if (!invStack.isEmpty() && invStack.is(holder)) {
                    totalInInv += invStack.getCount();
                }
            }
            // Учитываем и то, что сейчас лежит в сетке (clearGrid вернёт это в инвентарь)
            for (Slot slot : this.inputGridSlots) {
                ItemStack gridStack = slot.getItem();
                if (!gridStack.isEmpty() && gridStack.is(holder)) {
                    totalInInv += gridStack.getCount();
                }
            }
            int limit = Math.min(totalInInv, sample.getMaxStackSize());
            minMax = Math.min(minMax, limit);
        }

        return found ? Math.max(0, minMax) : 1;
    }
}
