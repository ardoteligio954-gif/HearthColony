package dev.hearthcolony.colony;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.hearthcolony.HearthColony;
import dev.hearthcolony.entity.Colonist;
import dev.hearthcolony.world.IslandBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Жизненный цикл колонии: загрузка/сохранение, тик, почтовые сутки, прокачка костра. */
public final class ColonyManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Colony colony;
	private static Path file;

	private ColonyManager() {}

	public static Colony colony() { return colony; }

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(ColonyManager::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> save());
		ServerTickEvents.END_SERVER_TICK.register(ColonyManager::tick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer(), server));
	}

	private static void load(MinecraftServer server) {
		file = server.getWorldPath(LevelResource.ROOT).resolve("hearthcolony.json");
		colony = new Colony();
		if (Files.exists(file)) {
			try (Reader r = Files.newBufferedReader(file)) {
				Colony loaded = GSON.fromJson(r, Colony.class);
				if (loaded != null) colony = loaded;
			} catch (Exception e) {
				HearthColony.LOGGER.error("Не удалось прочитать hearthcolony.json", e);
			}
		}
		IslandBuilder.reset();
	}

	public static void save() {
		if (colony == null || file == null) return;
		try {
			Files.writeString(file, GSON.toJson(colony));
		} catch (IOException e) {
			HearthColony.LOGGER.error("Не удалось сохранить колонию", e);
		}
	}

	private static void onJoin(ServerPlayer player, MinecraftServer server) {
		if (colony == null) return;
		if (!colony.founded) {
			IslandBuilder.start(server.overworld(), colony);
			player.displayClientMessage(Component.literal("[Hearth Colony] Создаём остров и домик с костром. Постойте на месте 10-20 секунд..."), false);
		} else {
			player.displayClientMessage(Component.literal("[Hearth Colony] Этап " + colony.stage() + ": " + colony.stageName()
					+ " | костёр ур." + colony.level + " | радиус " + colony.radius() + " | глубина до Y=" + colony.minY()), false);
		}
	}

	private static void tick(MinecraftServer server) {
		if (colony == null) return;
		ServerLevel level = server.overworld();
		if (!colony.founded) {
			if (IslandBuilder.running()) IslandBuilder.tick(level, colony);
			return;
		}
		int t = server.getTickCount();
		BarrierManager.tick(level, colony, t);
		if (t % 20 == 0) dailyMail(server, level);
		if (t % 40 == 0) Jobs.assign(level, colony);
		if (t % 6000 == 0) save();
	}

	/** Раз в игровые сутки в ящик приходит письмо. */
	private static void dailyMail(MinecraftServer server, ServerLevel level) {
		long day = TimeUtil.day(level);
		if (day > colony.lastMailDay) {
			colony.lastMailDay = day;
			colony.mailWaiting = true;
			server.getPlayerList().broadcastSystemMessage(Component.literal("[Почта] Утро нового дня: в почтовом ящике новое письмо."), false);
			save();
		}
	}

	public static List<Colonist> colonists(ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(Colonist.class), Entity::isAlive);
	}

	public static void registerPost(ServerLevel level, PostType type, BlockPos pos, LivingEntity placer) {
		if (colony == null || !colony.founded) return;
		colony.posts.removeIf(p -> p.pos == pos.asLong());
		colony.posts.add(new Colony.PostRec(type.name(), pos.asLong()));
		if (placer instanceof ServerPlayer sp)
			sp.displayClientMessage(Component.literal("Блок привязан к колонии: " + type.profession.title + ". Свободный житель займёт его сам."), false);
		save();
	}

	public static void releaseBed(BlockPos bed) {
		if (colony != null && bed != null) colony.claimedBeds.remove(bed.asLong());
	}

	/** Прокачка костра. force=true — для отладочной команды. */
	public static boolean tryLevelUp(ServerLevel level, ServerPlayer p, boolean force) {
		Colony c = colony;
		if (c.level >= Colony.MAX_LEVEL) {
			p.displayClientMessage(Component.literal("Костёр уже на максимальном уровне."), true);
			return false;
		}
		int need = Colony.NEED_RESIDENTS[c.level];
		int have = colonists(level).size();
		if (!force && have < need) {
			p.displayClientMessage(Component.literal("Для уровня " + (c.level + 1) + " нужно жителей: " + need + " (сейчас " + have + ")."), true);
			return false;
		}
		int oldStage = c.stage();
		c.level++;
		BlockPos h = c.hearth();
		level.playSound(null, h, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.FLAME, h.getX() + 0.5, h.getY() + 1, h.getZ() + 0.5, 60, 0.6, 0.6, 0.6, 0.05);
		var list = level.getServer().getPlayerList();
		list.broadcastSystemMessage(Component.literal("[Костёр] Уровень " + c.level + ": радиус " + c.radius() + ", копать можно до Y=" + c.minY()
				+ (c.minY() <= -64 ? " (бедрок)" : "")), false);
		if (c.stage() != oldStage)
			list.broadcastSystemMessage(Component.literal("=== ЭТАП " + c.stage() + ": " + c.stageName().toUpperCase() + " ==="), false);
		save();
		return true;
	}
}
