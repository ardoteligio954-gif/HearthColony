package dev.hearthcolony.colony;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Отладочные команды. БЕЗ аргументов и БЕЗ .requires(...) специально:
 * в 26.4 Brigadier-аргументы/requires роняют мир при загрузке (см. блог Fabric).
 * HOOK[26.4]: перед релизом добавить Commands.hasPermission(...) для админов.
 */
public final class HearthCommands {
	private HearthCommands() {}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(Commands.literal("hearth")
						.then(Commands.literal("status").executes(HearthCommands::status))
						.then(Commands.literal("levelup").executes(HearthCommands::levelUp))
						.then(Commands.literal("mail").executes(HearthCommands::mail))));
	}

	private static int status(CommandContext<CommandSourceStack> ctx) {
		Colony c = ColonyManager.colony();
		String text = (c == null || !c.founded) ? "Колония ещё не основана."
				: "Этап " + c.stage() + " (" + c.stageName() + "), костёр ур." + c.level + ", радиус " + c.radius()
				+ ", глубина до Y=" + c.minY() + ", постов: " + c.posts.size() + ", занято кроватей: " + c.claimedBeds.size()
				+ ", письмо: " + (c.mailWaiting ? "ждёт" : "нет") + ", квест: " + (c.questType.isEmpty() ? "нет" : c.questType);
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int levelUp(CommandContext<CommandSourceStack> ctx) {
		if (ctx.getSource().getEntity() instanceof ServerPlayer p && ColonyManager.colony() != null && ColonyManager.colony().founded)
			ColonyManager.tryLevelUp(p.level(), p, true);
		return 1;
	}

	private static int mail(CommandContext<CommandSourceStack> ctx) {
		Colony c = ColonyManager.colony();
		if (c != null) { c.mailWaiting = true; ColonyManager.save(); }
		ctx.getSource().sendSuccess(() -> Component.literal("Письмо положено в ящик."), false);
		return 1;
	}
}
