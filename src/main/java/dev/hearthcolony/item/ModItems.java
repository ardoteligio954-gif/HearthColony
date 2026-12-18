package dev.hearthcolony.item;

import dev.hearthcolony.HearthColony;
import dev.hearthcolony.block.ModBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

import java.util.function.Function;

public final class ModItems {
	public static final Item HEARTH_CORE = register("hearth_core", HearthCoreItem::new,
			new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	// HOOK[26.4]: Item.Properties#axe(ToolMaterial, attackDamage, attackSpeed)
	public static final Item LUMBERJACK_AXE = register("lumberjack_axe", Item::new,
			new Item.Properties().axe(ToolMaterial.IRON, 6.0F, -3.1F).rarity(Rarity.UNCOMMON));
	public static final Item MAILBOX = blockItem("mailbox", ModBlocks.MAILBOX);
	public static final Item LUMBERJACK_POST = blockItem("lumberjack_post", ModBlocks.LUMBERJACK_POST);
	public static final Item HUNTER_POST = blockItem("hunter_post", ModBlocks.HUNTER_POST);
	public static final Item BARRACKS_MARKER = blockItem("barracks_marker", ModBlocks.BARRACKS_MARKER);

	private ModItems() {}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, HearthColony.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
	}

	private static Item blockItem(String name, Block block) {
		return register(name, p -> new BlockItem(block, p.useBlockDescriptionPrefix()), new Item.Properties());
	}

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
			e.accept(HEARTH_CORE);
			e.accept(LUMBERJACK_AXE);
			e.accept(MAILBOX);
			e.accept(LUMBERJACK_POST);
			e.accept(HUNTER_POST);
			e.accept(BARRACKS_MARKER);
		});
	}
}
