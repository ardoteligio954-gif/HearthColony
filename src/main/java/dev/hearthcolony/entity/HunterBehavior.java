package dev.hearthcolony.entity;

import dev.hearthcolony.colony.Deposit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Охотится на домашний скот у поста, но не вырезает стадо (охотится только если >= 4 голов). */
final class HunterBehavior implements Behavior {
	private static final Set<EntityType<?>> PREY = Set.of(EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN);
	private LivingEntity target;
	private BlockPos lastKill;
	private int cooldown, collectIn = -1;

	@Override
	public void tick(Colonist c, ServerLevel level) {
		BlockPos post = c.post();
		if (collectIn >= 0 && --collectIn < 0 && lastKill != null) {
			Deposit.collect(level, lastKill, 8, post);
			lastKill = null;
		}
		if (cooldown > 0) { cooldown--; return; }

		if (target == null || !target.isAlive()) {
			List<LivingEntity> prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(post).inflate(24),
					e -> e.isAlive() && !e.isBaby() && PREY.contains(e.getType()));
			if (prey.size() < 4) { cooldown = 200; return; }
			target = prey.stream().min(Comparator.comparingDouble(c::distanceToSqr)).orElse(null);
			if (target == null) return;
		}
		if (c.distanceToSqr(target) > 6.25) {
			c.getNavigation().moveTo(target, 0.95);
			return;
		}
		c.getNavigation().stop();
		c.swing(InteractionHand.MAIN_HAND);
		// HOOK[26.4]: Entity#hurtServer(ServerLevel, DamageSource, float)
		target.hurtServer(level, c.damageSources().mobAttack(c), 8.0F);
		if (!target.isAlive()) {
			lastKill = target.blockPosition();
			target = null;
			collectIn = 20;
			cooldown = 60;
		} else {
			cooldown = 20;
		}
	}
}
