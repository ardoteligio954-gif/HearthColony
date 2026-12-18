package dev.hearthcolony.colony;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;

/** Радиальный барьер вокруг костра + нижний предел глубины (растут с уровнем костра). */
public final class BarrierManager {
	private BarrierManager() {}

	public static void init() {
		// копание
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
			if (!(world instanceof ServerLevel) || !(player instanceof ServerPlayer sp)) return true;
			return allowed(sp, pos, true);
		});
		// строительство (установка блока)
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (!(world instanceof ServerLevel) || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			if (player.getItemInHand(hand).getItem() instanceof BlockItem) {
				BlockPos target = hit.getBlockPos().relative(hit.getDirection());
				if (!allowed(sp, target, false)) return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	/** креатив/спектатор барьер не держит — для тестов переключайся в выживание */
	private static boolean bypass(Player p) { return p.isCreative() || p.isSpectator(); }

	private static boolean allowed(ServerPlayer sp, BlockPos pos, boolean breaking) {
		Colony c = ColonyManager.colony();
		if (c == null || !c.founded || bypass(sp)) return true;
		if (breaking && pos.equals(c.hearth())) {
			sp.displayClientMessage(Component.literal("Главный костёр колонии нельзя ломать."), true);
			return false;
		}
		if (!c.contains(pos.getX() + 0.5, pos.getZ() + 0.5)) {
			sp.displayClientMessage(Component.literal("За барьером колонии нельзя строить и копать. Прокачай костёр."), true);
			return false;
		}
		if (pos.getY() < c.minY()) {
			sp.displayClientMessage(Component.literal("Глубже нельзя: сейчас предел Y=" + c.minY() + ". Прокачай костёр."), true);
			return false;
		}
		return true;
	}

	public static void tick(ServerLevel level, Colony c, int t) {
		double cx = c.hx + 0.5, cz = c.hz + 0.5, r = c.radius();
		for (ServerPlayer p : level.players()) {
			if (bypass(p)) continue;
			double dx = p.getX() - cx, dz = p.getZ() - cz;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > r) {
				double k = (r - 1.5) / d;
				// HOOK[26.4]: ServerGamePacketListenerImpl#teleport(x,y,z,yRot,xRot)
				p.connection.teleport(cx + dx * k, p.getY(), cz + dz * k, p.getYRot(), p.getXRot());
				p.displayClientMessage(Component.literal("Барьер колонии (радиус " + c.radius() + "). Прокачай костёр, чтобы расширить."), true);
			} else if (d > r - 8 && t % 8 == 0) {
				ring(level, p, cx, cz, r, dx, dz);
			}
		}
	}

	/** Видимая «стена» из частиц на дуге рядом с игроком. */
	private static void ring(ServerLevel level, ServerPlayer p, double cx, double cz, double r, double dx, double dz) {
		double base = Math.atan2(dz, dx);
		for (int i = -5; i <= 5; i++) {
			double a = base + i * (2.0 / r);
			double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
			for (int dy = -1; dy <= 4; dy++)
				level.sendParticles(ParticleTypes.END_ROD, x, p.getY() + dy, z, 1, 0, 0, 0, 0.0);
		}
	}
}
