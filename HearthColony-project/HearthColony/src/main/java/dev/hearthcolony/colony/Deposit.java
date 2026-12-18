package dev.hearthcolony.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Склад поста: добыча кладётся в сундук рядом с постом, иначе выпадает на пост. */
public final class Deposit {
	private Deposit() {}

	public static void collect(ServerLevel level, BlockPos center, int radius, BlockPos post) {
		AABB box = new AABB(center).inflate(radius);
		for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box)) {
			ItemStack s = ie.getItem().copy();
			ie.discard();
			put(level, post, s);
		}
	}

	public static void put(ServerLevel level, BlockPos post, ItemStack stack) {
		Direction[] dirs = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
		for (Direction d : dirs) {
			if (stack.isEmpty()) return;
			BlockEntity be = level.getBlockEntity(post.relative(d));
			if (be instanceof Container cont) stack = insert(cont, stack);
		}
		if (!stack.isEmpty()) Block.popResource(level, post.above(), stack);
	}

	private static ItemStack insert(Container c, ItemStack in) {
		ItemStack s = in.copy();
		for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) {
			ItemStack t = c.getItem(i);
			if (!t.isEmpty() && ItemStack.isSameItemSameComponents(t, s)) {
				int move = Math.min(s.getCount(), t.getMaxStackSize() - t.getCount());
				if (move > 0) { t.grow(move); s.shrink(move); }
			}
		}
		for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) {
			if (c.getItem(i).isEmpty()) c.setItem(i, s.split(Math.min(s.getCount(), s.getMaxStackSize())));
		}
		c.setChanged();
		return s;
	}
}
