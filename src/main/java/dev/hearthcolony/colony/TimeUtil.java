package dev.hearthcolony.colony;

import net.minecraft.world.level.Level;

/**
 * Единственное место, где считаем время. HOOK[26.4]: в 26.x появились мировые часы;
 * если ночь/день разойдутся с реальными — заменить тело на новый API, остальной код не трогать.
 */
public final class TimeUtil {
	public static final long DAY = 24000L;
	/** новый мир стартует с dayTime=6000 */
	private static final long START_OFFSET = 6000L;

	private TimeUtil() {}

	private static long clock(Level level) { return level.getGameTime() + START_OFFSET; }
	public static long day(Level level) { return clock(level) / DAY; }
	public static boolean isNight(Level level) {
		long t = clock(level) % DAY;
		return t >= 13000L && t < 23000L;
	}
}
