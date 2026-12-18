package dev.hearthcolony.entity;

import dev.hearthcolony.colony.Deposit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** Ищет дерево рядом с постом, идёт к нему, валит целиком, сажает саженец, свозит добычу к посту. */
final class LumberjackBehavior implements Behavior {
	private static final int SEARCH = 18;
	private BlockPos target, lastBase;
	private int cooldown, collectIn = -1, stuck;
	private final Set<Long> ignore = new HashSet<>();

	@Override
	public void tick(Colonist c, ServerLevel level) {
		BlockPos post = c.post();
		if (collectIn >= 0 && --collectIn < 0 && lastBase != null) {
			Deposit.collect(level, lastBase, 10, post);
			lastBase = null;
		}
		if (cooldown > 0) { cooldown--; return; }

		if (target == null || !level.getBlockState(target).is(BlockTags.LOGS)) {
			target = findLog(c, level, post);
			if (target == null) {
				cooldown = 200;
				c.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.6);
				return;
			}
		}
		if (c.distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 12.0) {
			c.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.8);
			if (++stuck > 300) { ignore.add(target.asLong()); target = null; stuck = 0; }
			return;
		}
		stuck = 0;
		c.getNavigation().stop();
		c.swing(InteractionHand.MAIN_HAND);
		if (!chop(level, c, target)) {
			ignore.add(target.asLong());
			target = null;
			cooldown = 10;
			return;
		}
		lastBase = target;
		target = null;
		collectIn = 20;
		cooldown = c.hasLumberjackAxe() ? 40 : 120; // с кастомным топором вдвое+ быстрее
	}

	private BlockPos findLog(Colonist c, ServerLevel level, BlockPos post) {
		BlockPos best = null;
		double bd = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.betweenClosed(post.offset(-SEARCH, -3, -SEARCH), post.offset(SEARCH, 14, SEARCH))) {
			if (ignore.contains(p.asLong())) continue;
			if (!level.getBlockState(p).is(BlockTags.LOGS)) continue;
			if (!level.getBlockState(p.below()).is(BlockTags.DIRT)) continue; // нижнее бревно дерева
			double d = c.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
			if (d < bd) { bd = d; best = p.immutable(); }
		}
		return best;
	}

	/** false = это не дерево (мало листвы) — домики из брёвен не трогаем. */
	private boolean chop(ServerLevel level, Colonist c, BlockPos base) {
		Set<Long> seen = new HashSet<>();
		ArrayDeque<BlockPos> q = new ArrayDeque<>();
		List<BlockPos> logs = new ArrayList<>();
		q.add(base);
		seen.add(base.asLong());
		int leaves = 0;
		while (!q.isEmpty() && logs.size() < 160) {
			BlockPos p = q.poll();
			logs.add(p);
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				BlockPos n = p.offset(dx, dy, dz);
				if (!seen.add(n.asLong())) continue;
				BlockState s = level.getBlockState(n);
				if (s.is(BlockTags.LOGS)) q.add(n);
				else if (s.is(BlockTags.LEAVES)) leaves++;
			}
		}
		if (leaves < 3) return false;

		Block logBlock = level.getBlockState(base).getBlock();
		for (BlockPos p : logs) level.destroyBlock(p, true, c);
		replant(level, base, logBlock);
		return true;
	}

	private void replant(ServerLevel level, BlockPos base, Block log) {
		Identifier key = BuiltInRegistries.BLOCK.getKey(log);
		String path = key.getPath().replace("stripped_", "").replace("_log", "_sapling").replace("_wood", "_sapling");
		// HOOK[26.4]: Registry#getOptional(Identifier)
		Optional<Block> sap = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(key.getNamespace(), path));
		if (sap.isEmpty()) return;
		BlockState st = sap.get().defaultBlockState();
		if (level.getBlockState(base).isAir() && st.canSurvive(level, base)) level.setBlock(base, st, Block.UPDATE_ALL);
	}
}
