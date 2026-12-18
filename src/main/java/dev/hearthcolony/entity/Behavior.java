package dev.hearthcolony.entity;

import net.minecraft.server.level.ServerLevel;

/** Поведение одной профессии; вызывается WorkGoal каждый тик. */
interface Behavior {
	void tick(Colonist c, ServerLevel level);
}
