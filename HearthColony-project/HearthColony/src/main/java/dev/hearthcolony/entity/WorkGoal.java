package dev.hearthcolony.entity;

import dev.hearthcolony.colony.Profession;
import dev.hearthcolony.colony.TimeUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

final class WorkGoal extends Goal {
	private final Colonist mob;
	private final Behavior lumberjack = new LumberjackBehavior();
	private final Behavior hunter = new HunterBehavior();
	private final Behavior guard = new GuardBehavior();

	WorkGoal(Colonist mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		Profession p = mob.profession();
		if (p == Profession.NONE || mob.post() == null || !(mob.level() instanceof ServerLevel)) return false;
		return p == Profession.GUARD || !TimeUtil.isNight(mob.level());
	}

	@Override public boolean canContinueToUse() { return canUse(); }
	@Override public boolean requiresUpdateEveryTick() { return true; }

	@Override
	public void tick() {
		if (!(mob.level() instanceof ServerLevel sl)) return;
		switch (mob.profession()) {
			case LUMBERJACK -> lumberjack.tick(mob, sl);
			case HUNTER -> hunter.tick(mob, sl);
			case GUARD -> guard.tick(mob, sl);
			default -> { }
		}
	}
}
