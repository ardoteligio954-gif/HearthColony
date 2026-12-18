package dev.hearthcolony.entity;

import dev.hearthcolony.HearthColony;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	private static final ResourceKey<EntityType<?>> COLONIST_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, HearthColony.id("colonist"));

	// HOOK[26.4]: EntityType.Builder#build(ResourceKey) обязателен с 1.21.2
	public static final EntityType<Colonist> COLONIST = Registry.register(BuiltInRegistries.ENTITY_TYPE, COLONIST_KEY,
			EntityType.Builder.<Colonist>of(Colonist::new, MobCategory.MISC)
					.sized(0.6F, 1.95F).clientTrackingRange(10).build(COLONIST_KEY));

	private ModEntities() {}

	public static void init() {
		FabricDefaultAttributeRegistry.register(COLONIST, Colonist.createAttributes());
	}
}
