package justfatlard.baby_ender_dragon.gametest;

import justfatlard.baby_ender_dragon.api.DragonBreeds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;

/** Another mod's dragon, as far as the tests go: gravel is its egg, and it grows into a phantom. */
public final class GravelDragons implements DragonBreeds {
	static final Identifier ID = Identifier.fromNamespaceAndPath("baby-ender-dragon-gametest", "gravel");
	static final String SETTLED = "settled_where_it_grew";

	static BlockPos settledAt;

	@Override
	public void register(Registry registry) {
		registry.add(ID, Blocks.GRAVEL, Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon_exploding.png"),
			EntityTypes.PHANTOM, (phantom, home) -> {
				settledAt = home;
				phantom.addTag(SETTLED);
			});
	}
}
