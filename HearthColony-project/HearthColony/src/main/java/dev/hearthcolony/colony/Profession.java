package dev.hearthcolony.colony;

import java.util.Locale;

public enum Profession {
	NONE(0, "Безработный"), LUMBERJACK(1, "Лесоруб"), HUNTER(2, "Охотник"), GUARD(3, "Охранник");

	public final int id;
	public final String title;

	Profession(int id, String title) { this.id = id; this.title = title; }

	public static Profession byId(int id) {
		for (Profession p : values()) if (p.id == id) return p;
		return NONE;
	}

	public String textureName() { return name().toLowerCase(Locale.ROOT); }
}
