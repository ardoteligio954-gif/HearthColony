package dev.hearthcolony.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 6 «лесов» острова: сектора по углу. density = 1 дерево на N клеток. */
enum Species {
	OAK(Blocks.OAK_LOG, Blocks.OAK_LEAVES, 70),
	BIRCH(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 60),
	SPRUCE(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 45),
	DARK_OAK(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, 40),
	JUNGLE(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, 35),
	CHERRY(Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 80);

	final Block log, leaves;
	final int density;

	Species(Block log, Block leaves, int density) { this.log = log; this.leaves = leaves; this.density = density; }
}
