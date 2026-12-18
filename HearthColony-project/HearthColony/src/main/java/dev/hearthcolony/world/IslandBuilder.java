package dev.hearthcolony.world;

import dev.hearthcolony.colony.Colony;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Строит остров радиусом ~172 поверх мира-пресета "flat" (см. data/.../worldgen: вода до Y=63).
 * Работает по 2 чанка за тик. Фазы: TERRAIN -> TREES -> HUT. Идемпотентно (можно перезапускать).
 */
public final class IslandBuilder {
	public static final int R = 172;
	public static final int BASE_Y = 64;
	private static final int CHUNKS_PER_TICK = 2;

	private enum Phase { IDLE, TERRAIN, TREES, HUT }

	private static Phase phase = Phase.IDLE;
	private static List<int[]> order = new ArrayList<>();
	private static int idx;

	private IslandBuilder() {}

	public static void reset() { phase = Phase.IDLE; order.clear(); idx = 0; }
	public static boolean running() { return phase != Phase.IDLE; }

	public static void start(ServerLevel level, Colony c) {
		if (running() || c.founded) return;
		order = new ArrayList<>();
		for (int cx = -11; cx <= 10; cx++) for (int cz = -11; cz <= 10; cz++) {
			double d = Math.hypot(cx * 16 + 8, cz * 16 + 8);
			if (d <= R + 28) order.add(new int[]{cx, cz});
		}
		order.sort(Comparator.comparingDouble(a -> Math.hypot(a[0] * 16 + 8, a[1] * 16 + 8)));
		idx = 0;
		phase = Phase.TERRAIN;
	}

	public static void tick(ServerLevel level, Colony c) {
		switch (phase) {
			case TERRAIN -> {
				for (int i = 0; i < CHUNKS_PER_TICK && idx < order.size(); i++) terrain(level, order.get(idx++));
				if (idx >= order.size()) { idx = 0; phase = Phase.TREES; }
			}
			case TREES -> {
				for (int i = 0; i < CHUNKS_PER_TICK && idx < order.size(); i++) trees(level, order.get(idx++));
				if (idx >= order.size()) phase = Phase.HUT;
			}
			case HUT -> {
				HutBuilder.build(level, c);
				c.founded = true;
				phase = Phase.IDLE;
				for (ServerPlayer p : level.players()) {
					p.connection.teleport(1.5, c.hy, 2.5, 180f, 0f);
					p.displayClientMessage(Component.literal("[Hearth Colony] Остров готов. Ты в домике у костра. Нажми на почтовый ящик!"), false);
				}
				dev.hearthcolony.colony.ColonyManager.save();
			}
			default -> { }
		}
	}

	// ---------- форма острова ----------
	private static double dist(int x, int z) { return Math.hypot(x, z); }

	private static double edge(int x, int z) {
		double a = Math.atan2(z, x);
		return R * (0.86 + 0.07 * Math.sin(3 * a + 1.3) + 0.05 * Math.sin(5 * a + 4.1) + 0.03 * Math.sin(9 * a + 2.2));
	}

	/** Y верхнего блока или -1 вне острова */
	static int surface(int x, int z) {
		double d = dist(x, z), t = d / edge(x, z);
		if (t >= 1.0) return -1;
		double hill = Noise.fbm(x * 0.025, z * 0.025);
		double w = Noise.smooth(20, 44, d);            // центр плоский под деревню
		double rim = 1 - Noise.smooth(0.62, 0.97, t);  // к берегу спуск
		return BASE_Y + (int) Math.round(hill * 8 * w * rim);
	}

	static boolean beach(int x, int z) { return dist(x, z) / edge(x, z) > 0.9; }

	static Species sector(int x, int z) {
		double a = Math.atan2(z, x) + 0.35 * (Noise.value(x * 0.01, z * 0.01) - 0.5) * 2;
		int i = (int) Math.floor((a + Math.PI) / (2 * Math.PI) * 6);
		return Species.values()[Math.floorMod(i, 6)];
	}

	private static void set(ServerLevel l, int x, int y, int z, BlockState s) {
		l.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS);
	}

	private static void terrain(ServerLevel level, int[] ch) {
		int x0 = ch[0] << 4, z0 = ch[1] << 4;
		for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
			int x = x0 + dx, z = z0 + dz, top = surface(x, z);
			if (top < 0) continue;
			boolean sand = beach(x, z);
			BlockState topB = sand ? Blocks.SAND.defaultBlockState()
					: (sector(x, z) == Species.SPRUCE ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
			for (int y = 62; y <= top; y++) {
				BlockState s;
				if (y == top) s = topB;
				else if (y > top - 4) s = sand ? Blocks.SAND.defaultBlockState() : Blocks.DIRT.defaultBlockState();
				else s = Blocks.STONE.defaultBlockState();
				set(level, x, y, z, s);
			}
		}
	}

	private static void trees(ServerLevel level, int[] ch) {
		int x0 = ch[0] << 4, z0 = ch[1] << 4;
		for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
			int x = x0 + dx, z = z0 + dz, top = surface(x, z);
			if (top < 0 || dist(x, z) < 36 || beach(x, z)) continue;
			Species sp = sector(x, z);
			Random r = new Random(x * 73856093L ^ z * 19349663L);
			if (r.nextInt(sp.density) != 0) continue;
			TreeGen.place(level, sp, x, top + 1, z, r);
		}
	}
}
