package dev.hearthcolony.client;

import dev.hearthcolony.HearthColony;
import dev.hearthcolony.colony.Profession;
import dev.hearthcolony.entity.Colonist;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

/** Наряд = текстура по профессии (textures/entity/colonist/<profession>.png), модель — ванильный гуманоид. */
public class ColonistRenderer extends HumanoidMobRenderer<Colonist, ColonistRenderState, HumanoidModel<ColonistRenderState>> {
	private static final Identifier[] TEX = new Identifier[Profession.values().length];

	static {
		for (Profession p : Profession.values()) TEX[p.id] = HearthColony.id("textures/entity/colonist/" + p.textureName() + ".png");
	}

	public ColonistRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
	}

	@Override
	public ColonistRenderState createRenderState() { return new ColonistRenderState(); }

	@Override
	public void extractRenderState(Colonist entity, ColonistRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.profession = entity.profession().id;
	}

	@Override
	public Identifier getTextureLocation(ColonistRenderState state) { return TEX[state.profession]; }
}
