package dev.hearthcolony.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Простые деревья без Feature API: ствол + блоб/конус листвы. y = первый блок ствола. */
final class TreeGen {
	private TreeGen() {}

	static void place(ServerLevel level, Species sp, int x, int y, int z, Random r) {
		switch (sp) {
			case OAK -> blob(level, sp, x, y, z, 4 + r.nextInt(3), 2, r);
			case BIRCH -> blob(level, sp, x, y, z, 5 + r.nextInt(3), 2, r);
			case SPRUCE -> spruce(level, sp, x, y, z, 7 + r.nextInt(5));
			case DARK_OAK -> darkOak(level, sp, x, y, z, 6 + r.nextInt(3));
			case JUNGLE -> jungle(level, sp, x, y, z, 9 + r.nextInt(6), r);
			case CHERRY -> cherry(level, sp, x, y, z, 4 + r.nextInt(3));
		}
	}

	private static void log(ServerLevel l, Species sp, int x, int y, int z) {
		l.setBlock(new BlockPos(x, y, z), sp.log.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	private static void leaf(ServerLevel l, Species sp, int x, int y, int z) {
		BlockPos p = new BlockPos(x, y, z);
		if (!l.getBlockState(p).isAir()) return;
		BlockState s = sp.leaves.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		l.setBlock(p, s, Block.UPDATE_CLIENTS);
	}

	private static void blob(ServerLevel l, Species sp, int x, int y, int z, int h, int rad, Random r) {
		for (int i = 0; i < h; i++) log(l, sp, x, y + i, z);
		int cy = y + h;
		for (int dy = -2; dy <= 1; dy++) for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
			int rr = dy == 1 ? rad - 1 : rad;
			if (dx * dx + dz * dz > rr * rr + 1) continue;
			if (Math.abs(dx) == rad && Math.abs(dz) == rad && r.nextBoolean()) continue;
			leaf(l, sp, x + dx, cy + dy, z + dz);
		}
	}

	private static void spruce(ServerLevel l, Species sp, int x, int y, int z, int h) {
		for (int i = 0; i < h; i++) log(l, sp, x, y + i, z);
		for (int yy = y + 2; yy <= y + h; yy++) {
			int rad = Math.min(3, (y + h - yy + 1) / 2);
			for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++)
				if (dx * dx + dz * dz <= rad * rad + 1) leaf(l, sp, x + dx, yy, z + dz);
		}
	}

	private static void darkOak(ServerLevel l, Species sp, int x, int y, int z, int h) {
		for (int i = 0; i < h; i++) for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) log(l, sp, x + dx, y + i, z + dz);
		for (int dy = -1; dy <= 1; dy++) {
			int rad = dy == 1 ? 2 : 3;
			for (int dx = -rad; dx <= rad + 1; dx++) for (int dz = -rad; dz <= rad + 1; dz++) {
				double ex = dx - 0.5, ez = dz - 0.5;
				if (ex * ex + ez * ez <= rad * rad + 1) leaf(l, sp, x + dx, y + h + dy, z + dz);
			}
		}
	}

	private static void jungle(ServerLevel l, Species sp, int x, int y, int z, int h, Random r) {
		for (int i = 0; i < h; i++) log(l, sp, x, y + i, z);
		for (int dy = -1; dy <= 2; dy++) {
			int rad = dy == 2 ? 1 : 3;
			for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++)
				if (dx * dx + dz * dz <= rad * rad + 1) leaf(l, sp, x + dx, y + h + dy, z + dz);
		}
		for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
			if (dx * dx + dz * dz <= 5 && r.nextInt(3) > 0) leaf(l, sp, x + dx, y + h - 4, z + dz);
	}

	private static void cherry(ServerLevel l, Species sp, int x, int y, int z, int h) {
		for (int i = 0; i < h; i++) log(l, sp, x, y + i, z);
		for (int dy = -1; dy <= 1; dy++) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
			if (dx * dx + dz * dz + 2 * dy * dy <= 10) leaf(l, sp, x + dx, y + h + dy, z + dz);
	}
}
