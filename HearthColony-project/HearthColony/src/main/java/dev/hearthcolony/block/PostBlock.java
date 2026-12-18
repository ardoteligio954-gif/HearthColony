package dev.hearthcolony.block;

import dev.hearthcolony.colony.ColonyManager;
import dev.hearthcolony.colony.PostType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Пост лесоруба / охотника и казарменный маркер: регистрируются в колонии при установке. */
public class PostBlock extends Block {
	public final PostType type;

	public PostBlock(Properties props, PostType type) {
		super(props);
		this.type = type;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level instanceof ServerLevel sl) ColonyManager.registerPost(sl, type, pos, placer);
	}
}
