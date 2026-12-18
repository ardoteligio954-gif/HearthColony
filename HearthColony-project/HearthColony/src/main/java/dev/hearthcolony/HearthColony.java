package dev.hearthcolony;

import dev.hearthcolony.colony.BarrierManager;
import dev.hearthcolony.colony.ColonyManager;
import dev.hearthcolony.colony.HearthCommands;
import dev.hearthcolony.entity.ModEntities;
import dev.hearthcolony.block.ModBlocks;
import dev.hearthcolony.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HearthColony implements ModInitializer {
	public static final String MOD_ID = "hearthcolony";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// HOOK[26.4]: Identifier (ex-ResourceLocation), фабрика fromNamespaceAndPath
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.init();   // блоки -> предметы -> сущности: порядок важен
		ModItems.init();
		ModEntities.init();
		ColonyManager.init();
		BarrierManager.init();
		HearthCommands.init();
		LOGGER.info("Hearth Colony loaded");
	}
}
