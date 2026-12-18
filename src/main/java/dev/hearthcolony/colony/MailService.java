package dev.hearthcolony.colony;

import dev.hearthcolony.entity.Colonist;
import dev.hearthcolony.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.Random;

/** Почтовый ящик: утром приходит письмо; HOUSE -> +1 житель, SUPPLY -> ресурсы (когда мест нет). */
public final class MailService {
	private static final String[] NAMES = {"Иван", "Пётр", "Мария", "Анна", "Фёдор", "Лена", "Олег", "Вера", "Тимур", "Нина", "Глеб", "Зоя"};
	private static final Random RNG = new Random();

	private MailService() {}

	private static void say(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s), false); }

	public static void interact(ServerLevel level, ServerPlayer p, BlockPos box) {
		Colony c = ColonyManager.colony();
		if (c == null || !c.founded) { say(p, "Колония ещё не основана."); return; }
		if (!c.contains(box.getX() + 0.5, box.getZ() + 0.5)) { say(p, "Ящик вне барьера колонии не работает."); return; }

		if (c.questType.isEmpty()) {
			if (!c.mailWaiting) { say(p, "[Почта] Писем нет. Почтальон приходит каждое утро."); return; }
			issue(level, p, c);
			return;
		}
		if (c.questType.equals("HOUSE")) completeHouse(level, p, c);
		else completeSupply(p, c);
	}

	private static void issue(ServerLevel level, ServerPlayer p, Colony c) {
		c.mailWaiting = false;
		int residents = ColonyManager.colonists(level).size();
		if (residents < c.capacity()) {
			c.questType = "HOUSE";
			say(p, "[Письмо] Нужен дом для нового жителя! Построй замкнутое здание с крышей, дверью и кроватью внутри "
					+ "(высота от " + c.minHouseHeight() + " до " + Colony.MAX_HOUSE_HEIGHT + " блоков). Закрой дверь и нажми на ящик снова.");
		} else {
			c.questType = "SUPPLY";
			c.questAmount = 16 * c.stage();
			say(p, "[Письмо] Мест для жителей нет. Колонии нужно брёвен: " + c.questAmount + ". Принеси и нажми на ящик (или прокачай костёр).");
		}
		ColonyManager.save();
	}

	private static void completeHouse(ServerLevel level, ServerPlayer p, Colony c) {
		String[] why = {"подходящей кровати рядом нет (ищу в 24 блоках от тебя)"};
		BlockPos bed = findFreeHouseBed(level, p, c, why);
		if (bed == null) { say(p, "[Почта] Дом не принят: " + why[0]); return; }
		c.claimedBeds.add(bed.asLong());
		Colonist col = new Colonist(ModEntities.COLONIST, level);
		col.setPos(bed.getX() + 0.5, bed.getY() + 1, bed.getZ() + 0.5);
		col.setHome(bed);
		col.setCustomName(Component.literal(NAMES[RNG.nextInt(NAMES.length)]));
		level.addFreshEntity(col);
		c.questType = "";
		p.giveExperiencePoints(50);
		say(p, "[Почта] Дом принят! В колонию вселился новый житель. Поставь пост профессии, чтобы он начал работать.");
		ColonyManager.save();
	}

	private static BlockPos findFreeHouseBed(ServerLevel level, ServerPlayer p, Colony c, String[] why) {
		BlockPos o = p.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(-24, -10, -24), o.offset(24, 14, 24))) {
			BlockState s = level.getBlockState(pos);
			if (!(s.getBlock() instanceof BedBlock) || s.getValue(BedBlock.PART) != BedPart.HEAD) continue;
			if (c.claimedBeds.contains(pos.asLong()) || !c.contains(pos.getX() + 0.5, pos.getZ() + 0.5)) continue;
			BlockPos bed = pos.immutable();
			HouseScanner.Result r = HouseScanner.scan(level, bed, c.minHouseHeight());
			if (r.ok()) return bed;
			why[0] = r.reason();
		}
		return null;
	}

	private static void completeSupply(ServerPlayer p, Colony c) {
		Inventory inv = p.getInventory();
		int have = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(ItemTags.LOGS)) have += s.getCount();
		}
		if (have < c.questAmount) { say(p, "[Почта] Нужно брёвен: " + c.questAmount + ", у тебя " + have + "."); return; }
		int left = c.questAmount;
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (!s.is(ItemTags.LOGS)) continue;
			int take = Math.min(left, s.getCount());
			s.shrink(take);
			left -= take;
		}
		ItemStack reward = new ItemStack(Items.IRON_INGOT, 4 * c.stage());
		if (!inv.add(reward)) p.drop(reward, false);
		c.questType = "";
		say(p, "[Почта] Бревна приняты. Награда: железо x" + (4 * c.stage()) + ".");
		ColonyManager.save();
	}
}
