package dev.hearthcolony.colony;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Всё состояние колонии. Сериализуется Gson-ом в <world>/hearthcolony.json. */
public final class Colony {
	// уровень костра 1..9 ; этапы: 1-3 Деревня, 4-6 Небольшой город, 7-9 Весь остров
	public static final int MAX_LEVEL = 9;
	public static final int[] RADIUS = {32, 40, 48, 64, 80, 96, 120, 148, 176};
	public static final int[] MIN_Y = {56, 44, 32, 16, 0, -20, -40, -56, -64}; // -64 = бедрок
	/** жителей, нужных чтобы ПЕРЕЙТИ на уровень i+1 (индекс = текущий уровень) */
	public static final int[] NEED_RESIDENTS = {0, 0, 0, 3, 4, 6, 10, 14, 18};
	public static final int[] CAPACITY = {6, 16, 40};
	public static final String[] STAGE_NAMES = {"Деревня", "Небольшой город", "Весь остров"};
	public static final int MAX_HOUSE_HEIGHT = 14;

	public boolean founded;
	public int hx, hy, hz;
	public int level = 1;
	public long lastMailDay = -1;
	public boolean mailWaiting;
	public String questType = "";
	public int questAmount;
	public List<PostRec> posts = new ArrayList<>();
	public Set<Long> claimedBeds = new HashSet<>();

	public static final class PostRec {
		public String type;
		public long pos;
		public PostRec() {}
		public PostRec(String type, long pos) { this.type = type; this.pos = pos; }
	}

	public int stage() { return level <= 3 ? 1 : level <= 6 ? 2 : 3; }
	public String stageName() { return STAGE_NAMES[stage() - 1]; }
	public int radius() { return RADIUS[level - 1]; }
	public int minY() { return MIN_Y[level - 1]; }
	public int capacity() { return CAPACITY[stage() - 1]; }
	public BlockPos hearth() { return new BlockPos(hx, hy, hz); }
	public int minHouseHeight() { return stage() == 1 ? 3 : stage() == 2 ? 6 : 8; }

	public boolean contains(double x, double z) {
		double dx = x - (hx + 0.5), dz = z - (hz + 0.5);
		return dx * dx + dz * dz <= (double) radius() * radius();
	}
}
