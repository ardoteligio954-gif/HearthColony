package dev.hearthcolony.colony;

import dev.hearthcolony.entity.Colonist;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Привязка свободных жителей к постам: ближайший свободный пост -> профессия, наряд, инструмент. */
public final class Jobs {
	private Jobs() {}

	public static void assign(ServerLevel level, Colony c) {
		List<Colonist> all = ColonyManager.colonists(level);

		// 1. убрать посты, которых больше нет
		c.posts.removeIf(p -> {
			BlockPos bp = BlockPos.of(p.pos);
			if (!level.isLoaded(bp)) return false;
			return level.getBlockState(bp).getBlock() != PostType.valueOf(p.type).block();
		});

		// 2. посчитать нагрузку, освободить работников исчезнувших постов
		Map<Long, Integer> load = new HashMap<>();
		for (Colonist col : all) {
			BlockPos post = col.post();
			if (post == null) continue;
			long key = post.asLong();
			boolean exists = c.posts.stream().anyMatch(p -> p.pos == key);
			if (!exists) col.unassign();
			else load.merge(key, 1, Integer::sum);
		}

		// 3. раздать безработных
		for (Colonist col : all) {
			if (col.profession() != Profession.NONE) continue;
			Colony.PostRec best = null;
			double bestD = Double.MAX_VALUE;
			for (Colony.PostRec p : c.posts) {
				BlockPos bp = BlockPos.of(p.pos);
				if (load.getOrDefault(p.pos, 0) >= capacity(level, PostType.valueOf(p.type), bp)) continue;
				double d = col.distanceToSqr(Vec3.atCenterOf(bp));
				if (d < bestD) { bestD = d; best = p; }
			}
			if (best != null) {
				col.assign(PostType.valueOf(best.type).profession, BlockPos.of(best.pos));
				load.merge(best.pos, 1, Integer::sum);
			}
		}
	}

	/** Лесоруб/охотник: 1 на пост. Казарма: сколько кроватей в 10 блоках (минимум 1). */
	private static int capacity(ServerLevel level, PostType type, BlockPos pos) {
		if (type != PostType.BARRACKS) return 1;
		int beds = 0;
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-10, -3, -10), pos.offset(10, 4, 10))) {
			BlockState s = level.getBlockState(p);
			if (s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD) beds++;
		}
		return Math.max(1, beds);
	}
}
