package dev.hearthcolony.entity;

import dev.hearthcolony.colony.ColonyManager;
import dev.hearthcolony.colony.Profession;
import dev.hearthcolony.colony.TimeUtil;
import dev.hearthcolony.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

/** Разумный житель. Профессия = синхронизируемое поле -> клиент выбирает текстуру-наряд. */
public class Colonist extends PathfinderMob {
	private static final EntityDataAccessor<Integer> DATA_PROF =
			SynchedEntityData.defineId(Colonist.class, EntityDataSerializers.INT);
	private static final long NONE = Long.MIN_VALUE;

	private BlockPos post;
	private BlockPos home;
	private final WorkGoal workGoal = new WorkGoal(this);

	public Colonist(EntityType<? extends Colonist> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 24.0)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.ATTACK_DAMAGE, 4.0)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PROF, 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SleepGoal());
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 10.0F, 0.8, 1.0) {
			@Override public boolean canUse() { return profession() != Profession.GUARD && super.canUse(); }
		});
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true) {
			@Override public boolean canUse() { return profession() == Profession.GUARD && super.canUse(); }
			@Override public boolean canContinueToUse() { return profession() == Profession.GUARD && super.canContinueToUse(); }
		});
		goalSelector.addGoal(4, workGoal);
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
			@Override public boolean canUse() { return profession() == Profession.GUARD && super.canUse(); }
		});
	}

	// ---- профессия / привязки ----
	public Profession profession() { return Profession.byId(entityData.get(DATA_PROF)); }
	public BlockPos post() { return post; }
	public BlockPos home() { return home; }
	public void setHome(BlockPos p) { this.home = p; }
	public boolean hasLumberjackAxe() { return getMainHandItem().is(ModItems.LUMBERJACK_AXE); }

	public void assign(Profession prof, BlockPos postPos) {
		entityData.set(DATA_PROF, prof.id);
		this.post = postPos;
		ItemStack hand = switch (prof) {
			case LUMBERJACK -> new ItemStack(ModItems.LUMBERJACK_AXE);
			case HUNTER -> new ItemStack(Items.BOW);   // визуально; охота в ближнем бою
			case GUARD -> new ItemStack(Items.IRON_SWORD);
			default -> ItemStack.EMPTY;
		};
		setItemSlot(EquipmentSlot.MAINHAND, hand);
		getNavigation().stop();
	}

	public void unassign() { assign(Profession.NONE, null); }

	// ---- сохранение (HOOK[26.4]: ValueInput/ValueOutput вместо CompoundTag) ----
	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putInt("Prof", profession().id);
		out.putLong("Post", post == null ? NONE : post.asLong());
		out.putLong("Home", home == null ? NONE : home.asLong());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		entityData.set(DATA_PROF, in.getIntOr("Prof", 0));
		long p = in.getLongOr("Post", NONE), h = in.getLongOr("Home", NONE);
		post = p == NONE ? null : BlockPos.of(p);
		home = h == NONE ? null : BlockPos.of(h);
	}

	@Override
	public void die(DamageSource source) {
		if (home != null && level() instanceof ServerLevel) ColonyManager.releaseBed(home);
		super.die(source);
	}

	/** Ночью (кроме охраны) идут к своей кровати и стоят там. */
	private final class SleepGoal extends Goal {
		SleepGoal() { setFlags(EnumSet.of(Goal.Flag.MOVE)); }

		@Override public boolean canUse() {
			return home != null && profession() != Profession.GUARD && TimeUtil.isNight(level());
		}
		@Override public boolean canContinueToUse() { return canUse(); }
		@Override public void tick() {
			double x = home.getX() + 0.5, y = home.getY(), z = home.getZ() + 0.5;
			if (distanceToSqr(x, y, z) > 4.0) getNavigation().moveTo(x, y, z, 0.7);
			else getNavigation().stop();
		}
	}
}
