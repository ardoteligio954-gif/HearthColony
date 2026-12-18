package dev.hearthcolony.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Random;

/** Патрулирует вокруг казарменного маркера; бой делают MeleeAttackGoal + NearestAttackableTargetGoal. */
final class GuardBehavior implements Behavior {
	private static final Random RNG = new Random();
	private int wait;

	@Override
	public void tick(Colonist c, ServerLevel level) {
		if (c.getTarget() != null) return; // идёт бой
		if (wait-- > 0) return;
		BlockPos m = c.post();
		double x = m.getX() + 0.5 + (RNG.nextInt(25) - 12);
		double z = m.getZ() + 0.5 + (RNG.nextInt(25) - 12);
		c.getNavigation().moveTo(x, m.getY(), z, 0.6);
		wait = 100 + RNG.nextInt(100);
	}
}
