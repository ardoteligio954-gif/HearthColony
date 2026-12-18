package dev.hearthcolony.colony;

import dev.hearthcolony.block.ModBlocks;
import net.minecraft.world.level.block.Block;

public enum PostType {
	LUMBERJACK(Profession.LUMBERJACK), HUNTER(Profession.HUNTER), BARRACKS(Profession.GUARD);

	public final Profession profession;

	PostType(Profession p) { this.profession = p; }

	public Block block() {
		return switch (this) {
			case LUMBERJACK -> ModBlocks.LUMBERJACK_POST;
			case HUNTER -> ModBlocks.HUNTER_POST;
			case BARRACKS -> ModBlocks.BARRACKS_MARKER;
		};
	}
}
