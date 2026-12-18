package dev.hearthcolony.block;

import dev.hearthcolony.HearthColony;
import dev.hearthcolony.colony.PostType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class ModBlocks {
	// HOOK[26.4]: .sound(SoundType) заменён на BlockSoundSets — звук блоков пока не задаём
	public static final Block MAILBOX = register("mailbox", MailboxBlock::new,
			BlockBehaviour.Properties.of().strength(2.0F).noOcclusion());
	public static final Block LUMBERJACK_POST = register("lumberjack_post",
			p -> new PostBlock(p, PostType.LUMBERJACK), BlockBehaviour.Properties.of().strength(2.0F));
	public static final Block HUNTER_POST = register("hunter_post",
			p -> new PostBlock(p, PostType.HUNTER), BlockBehaviour.Properties.of().strength(2.0F));
	public static final Block BARRACKS_MARKER = register("barracks_marker",
			p -> new PostBlock(p, PostType.BARRACKS), BlockBehaviour.Properties.of().strength(2.5F));

	private ModBlocks() {}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, HearthColony.id(name));
		Block block = factory.apply(props.setId(key)); // setId обязателен с 1.21.2
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static void init() {}
}
