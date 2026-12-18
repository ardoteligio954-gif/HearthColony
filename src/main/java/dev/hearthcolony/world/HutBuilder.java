package dev.hearthcolony.world;

import dev.hearthcolony.block.ModBlocks;
import dev.hearthcolony.colony.Colony;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Стартовый домик 9x9 (внутри 7x7x4) с костром в центре, двумя кроватями, дверью и почтовым ящиком. */
final class HutBuilder {
	private static final int G = IslandBuilder.BASE_Y; // уровень земли в центре

	private HutBuilder() {}

	private static void set(ServerLevel l, int x, int y, int z, BlockState s) {
		l.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_ALL);
	}

	static void build(ServerLevel l, Colony c) {
		BlockState air = Blocks.AIR.defaultBlockState();
		// площадка и очистка объёма
		for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
			set(l, x, G, z, Blocks.GRASS_BLOCK.defaultBlockState());
			for (int y = G + 1; y <= G + 12; y++) set(l, x, y, z, air);
		}
		// пол
		for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) set(l, x, G, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
		// стены (4 блока), угловые брёвна, окна
		for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
			if (Math.abs(x) != 4 && Math.abs(z) != 4) continue;
			for (int y = G + 1; y <= G + 4; y++) {
				BlockState s;
				if (Math.abs(x) == 4 && Math.abs(z) == 4) s = Blocks.OAK_LOG.defaultBlockState();
				else if ((y == G + 2 || y == G + 3) && ((Math.abs(x) == 4 && Math.abs(z) == 2) || (z == 4 && Math.abs(x) == 2))) s = Blocks.GLASS.defaultBlockState();
				else s = Blocks.OAK_PLANKS.defaultBlockState();
				set(l, x, y, z, s);
			}
		}
		// крыша-пирамида (потолок на G+5)
		for (int k = 0; k <= 4; k++) {
			int half = 4 - k;
			for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++)
				set(l, x, G + 5 + k, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
		}
		// дверь на севере (z=-4)
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
		set(l, 0, G + 1, -4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		set(l, 0, G + 2, -4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		// костёр — сердце колонии
		set(l, 0, G + 1, 0, Blocks.CAMPFIRE.defaultBlockState());
		// две кровати у западной стены (голова на +z)
		bed(l, -3, G + 1, -2);
		bed(l, -3, G + 1, 1);
		// почтовый ящик у двери
		set(l, 3, G + 1, -3, ModBlocks.MAILBOX.defaultBlockState());
		// факелы
		set(l, 3, G + 1, 3, Blocks.TORCH.defaultBlockState());
		set(l, -3, G + 1, 3, Blocks.TORCH.defaultBlockState());

		c.hx = 0; c.hy = G + 1; c.hz = 0;
	}

	private static void bed(ServerLevel l, int x, int y, int footZ) {
		BlockState base = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		set(l, x, y, footZ, base.setValue(BedBlock.PART, BedPart.FOOT));
		set(l, x, y, footZ + 1, base.setValue(BedBlock.PART, BedPart.HEAD));
	}
}
