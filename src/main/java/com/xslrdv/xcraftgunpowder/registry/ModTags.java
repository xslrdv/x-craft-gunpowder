package com.xslrdv.xcraftgunpowder.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static final TagKey<Item> PICKAXE_TOOLS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("xcraftgunpowder", "pickaxe_tools"));
    public static final TagKey<Item> SHOVEL_TOOLS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("xcraftgunpowder", "shovel_tools"));
}
