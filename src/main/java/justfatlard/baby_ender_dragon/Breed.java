package justfatlard.baby_ender_dragon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import justfatlard.baby_ender_dragon.api.DragonBreeds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Which dragon a hatchling is: the egg it comes from, the skin it wears, and what it grows into.
 * The ender dragon is the first; other mods add theirs through {@link DragonBreeds}.
 */
public record Breed<T extends Mob>(Identifier id, Block egg, Identifier skin, EntityType<T> adult,
		BiConsumer<T, BlockPos> settle) {

	public static final Breed<?> ENDER = new Breed<>(Identifier.withDefaultNamespace("ender_dragon"), Blocks.DRAGON_EGG,
		Hatchlings.SKIN, EntityTypes.ENDER_DRAGON, (adult, home) -> {
			// It circles and perches over where it grew up, as it would over the End's portal.
			adult.setFightOrigin(home);
			adult.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
		});

	private static final Map<Identifier, Breed<?>> BY_ID = new HashMap<>();
	private static final Map<Block, Breed<?>> BY_EGG = new HashMap<>();

	/** What this breed adds to a stage's body, if its mod ships any for it: {@link DragonBreeds} says where. */
	public Identifier shape(Stage stage) {
		Identifier shape = DragonBreeds.shape(id, stage.id);
		String file = "assets/" + shape.getNamespace() + "/pandorical/entity_models/" + shape.getPath() + ".json";
		return FabricLoader.getInstance().getModContainer(shape.getNamespace()).flatMap(mod -> mod.findPath(file)).isPresent() ? shape : Hatchlings.OWN_SHAPE;
	}

	static void register() {
		add(ENDER);
		DragonBreeds.Registry registry = new DragonBreeds.Registry() {
			@Override
			public <T extends Mob> void add(Identifier id, Block egg, Identifier skin, EntityType<T> adult, BiConsumer<T, BlockPos> settle) {
				if (!(egg instanceof FallingBlock)) throw new IllegalArgumentException(id + "'s egg is not a falling block, so it would never be noticed in lava");
				Breed.add(new Breed<>(id, egg, skin, adult, settle));
			}
		};
		FabricLoader.getInstance().getEntrypoints(DragonBreeds.ENTRYPOINT, DragonBreeds.class)
			.forEach(breeds -> breeds.register(registry));
	}

	private static void add(Breed<?> breed) {
		if (BY_ID.containsKey(breed.id)) throw new IllegalArgumentException("two dragon breeds called " + breed.id);
		if (BY_EGG.containsKey(breed.egg)) throw new IllegalArgumentException(breed.id + " has the same egg as " + BY_EGG.get(breed.egg).id);
		BY_ID.put(breed.id, breed);
		BY_EGG.put(breed.egg, breed);
	}

	/** The breed an egg is of, or null for a block that is no dragon's egg. */
	public static @Nullable Breed<?> ofEgg(BlockState state) {
		return BY_EGG.get(state.getBlock());
	}

	/** Null for a breed whose mod is not installed. */
	public static @Nullable Breed<?> byId(Identifier id) {
		return BY_ID.get(id);
	}
}
