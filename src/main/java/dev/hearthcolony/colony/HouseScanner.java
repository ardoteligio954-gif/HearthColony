package dev.hearthcolony.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.*;

/** Проверка "дом": герметичное помещение с кроватью, крышей, высотой <= 14. */
public final class HouseScanner {
	private static final int MAX_CELLS = 2500;

	public record Result(boolean ok, String reason, int cells, int height, List<BlockPos> beds) {}

	private static Result fail(String why) { return new Result(false, why, 0, 0, List.of()); }

	public static boolean passable(ServerLevel level, BlockPos p) {
		return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
	}

	public static Result scan(ServerLevel level, BlockPos bed, int minHeight) {
		BlockPos start = bed.above();
		if (!passable(level, start)) return fail("над кроватью нет свободного места");
		Set<Long> seen = new HashSet<>();
		ArrayDeque<BlockPos> q = new ArrayDeque<>();
		List<BlockPos> beds = new ArrayList<>();
		q.add(start);
		seen.add(start.asLong());
		int minY = start.getY(), maxY = start.getY();
		while (!q.isEmpty()) {
			BlockPos p = q.poll();
			if (seen.size() > MAX_CELLS) return fail("помещение слишком большое или не замкнуто");
			if (level.canSeeSky(p)) return fail("помещение открыто небу: нет крыши, окна без стекла или открытая дверь");
			minY = Math.min(minY, p.getY());
			maxY = Math.max(maxY, p.getY());
			if (maxY - minY + 1 > Colony.MAX_HOUSE_HEIGHT) return fail("помещение выше " + Colony.MAX_HOUSE_HEIGHT + " блоков или дыра в стене");
			BlockState below = level.getBlockState(p.below());
			if (below.getBlock() instanceof BedBlock && below.getValue(BedBlock.PART) == BedPart.HEAD) beds.add(p.below());
			for (Direction d : Direction.values()) {
				BlockPos n = p.relative(d);
				if (seen.contains(n.asLong()) || !passable(level, n)) continue;
				seen.add(n.asLong());
				q.add(n);
			}
		}
		int height = maxY - minY + 1;
		if (seen.size() < 10) return fail("слишком тесно (нужно хотя бы 10 клеток внутри)");
		if (height < minHeight) return fail("слишком низко: нужна высота от " + minHeight + " блоков");
		return new Result(true, "", seen.size(), height, beds);
	}
}
