package dev.hearthcolony.world;

/** Свой value-noise: детерминированный, без зависимостей от API Minecraft. */
final class Noise {
	private Noise() {}

	private static double hash(int x, int z) {
		long h = x * 374761393L + z * 668265263L + 1442695040888963407L;
		h = (h ^ (h >>> 13)) * 1274126177L;
		h ^= h >>> 16;
		return (h & 0xFFFFFF) / (double) 0x1000000;
	}

	static double value(double x, double z) {
		int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
		double xf = x - xi, zf = z - zi;
		double u = xf * xf * (3 - 2 * xf), v = zf * zf * (3 - 2 * zf);
		double a = hash(xi, zi), b = hash(xi + 1, zi), c = hash(xi, zi + 1), d = hash(xi + 1, zi + 1);
		double top = a + (b - a) * u, bot = c + (d - c) * u;
		return top + (bot - top) * v;
	}

	static double fbm(double x, double z) {
		return 0.6 * value(x, z) + 0.3 * value(x * 2.1 + 17, z * 2.1 + 9) + 0.1 * value(x * 4.3 + 3, z * 4.3 + 31);
	}

	static double smooth(double a, double b, double v) {
		double t = Math.max(0, Math.min(1, (v - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}
}
