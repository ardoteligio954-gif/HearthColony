package dev.hearthcolony.item;

import dev.hearthcolony.colony.Colony;
import dev.hearthcolony.colony.ColonyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** ПКМ по костру колонии = повышение уровня костра (радиус, глубина, этап). */
public class HearthCoreItem extends Item {
	public HearthCoreItem(Properties props) { super(props); }

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		Level level = ctx.getLevel();
		if (!(level instanceof ServerLevel sl) || !(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
		Colony c = ColonyManager.colony();
		if (c == null || !c.founded) return InteractionResult.PASS;
		BlockPos pos = ctx.getClickedPos();
		var st = level.getBlockState(pos);
		if (!st.is(Blocks.CAMPFIRE) && !st.is(Blocks.SOUL_CAMPFIRE)) return InteractionResult.PASS;
		if (pos.distSqr(c.hearth()) > 2) {
			sp.displayClientMessage(Component.literal("Это не главный костёр колонии."), true);
			return InteractionResult.FAIL;
		}
		if (ColonyManager.tryLevelUp(sl, sp, false) && !sp.isCreative()) ctx.getItemInHand().shrink(1);
		return InteractionResult.SUCCESS;
	}
}
