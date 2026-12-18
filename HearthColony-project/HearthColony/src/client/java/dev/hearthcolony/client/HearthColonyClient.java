package dev.hearthcolony.client;

import dev.hearthcolony.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.registries.BuiltInClientRegistries;

public class HearthColonyClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// HOOK[26.4]: клиентские реестры. Если компилятор просит каст —
		// EntityRenderers.register((WritableRegistry<EntityRendererProvider<?,?>>) BuiltInClientRegistries.ENTITY_RENDERER, ...)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.COLONIST, ColonistRenderer::new);
	}
}
