package com.xslrdv.xcraftgunpowder.registry;

import com.xslrdv.xcraftgunpowder.XCraftGunpowder;
import com.xslrdv.xcraftgunpowder.recipe.ToolCraftingRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, XCraftGunpowder.MODID);

        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ToolCraftingRecipe>> TOOL_SHAPELESS_SERIALIZER =
            SERIALIZERS.register(
                "tool_shapeless",
                () -> new RecipeSerializer<>(ToolCraftingRecipe.CODEC, ToolCraftingRecipe.STREAM_CODEC));

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
