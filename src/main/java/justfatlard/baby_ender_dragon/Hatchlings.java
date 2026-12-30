package justfatlard.baby_ender_dragon;

import java.util.EnumMap;
import java.util.Map;

import justfatlard.pandorical.api.EntityRegistration;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * A hatchling's entity type for each {@link Stage}, and how Pandorical draws them.
 *
 * <p>Each stage is its own body on a Pandorical client: the ender dragon's own cubes and skin, cut
 * down and posed for its age by {@code generate_models.py}, with a head too big for it while it is
 * small. There is no vanilla mob to stand in, so a client without Pandorical is not sent one.
 */
public final class Hatchlings {
	private Hatchlings() {}

	/** The ender dragon's own skin, which every client has. */
	public static final Identifier SKIN = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");
	/** A model that changes nothing, to hang one hatchling's own skin on: the skin a type is registered with is every one's. */
	static final Identifier OWN_SHAPE = Identifier.fromNamespaceAndPath(Main.MOD_ID, "own_shape");
	/** Laid over the skin of a saddled hatchling, on the same body: from generate_saddle.py. */
	public static final Identifier SADDLE = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/saddle.png");
	/** Laid over one a golden dandelion holds at its stage, alone and with its saddle: from generate_crown.py. */
	public static final Identifier CROWN = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/crown.png");
	public static final Identifier SADDLE_AND_CROWN = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/saddle_and_crown.png");

	private static final Map<Stage, EntityType<Hatchling>> TYPES = new EnumMap<>(Stage.class);
	private static final Map<EntityType<?>, Stage> STAGES = new java.util.HashMap<>();

	static {
		for (Stage stage : Stage.values()) {
			Identifier id = Identifier.fromNamespaceAndPath(Main.MOD_ID, stage.id);
			EntityType<Hatchling> type = FabricEntityType.Builder.<Hatchling>createMob(Hatchling::new,
					MobCategory.CREATURE, mob -> mob.defaultAttributes(() -> Hatchling.createAttributes(stage)))
				.sized(stage.width, stage.height)
				// Born in lava, and at home in it.
				.fireImmune()
				// A ridden hatchling is moved by the server, so its rider wants every tick of it.
				.updateInterval(stage.rideable() ? 1 : 3)
				.build(ResourceKey.create(Registries.ENTITY_TYPE, id));
			TYPES.put(stage, type);
			STAGES.put(type, stage);
		}
	}

	public static EntityType<Hatchling> type(Stage stage) {
		return TYPES.get(stage);
	}

	public static Stage stage(EntityType<?> type) {
		Stage stage = STAGES.get(type);
		if (stage == null) throw new IllegalArgumentException("not a hatchling: " + EntityType.getKey(type));
		return stage;
	}

	public static void register() {
		for (Stage stage : Stage.values()) {
			Identifier id = Identifier.fromNamespaceAndPath(Main.MOD_ID, stage.id);
			Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type(stage));
			PandoricalApi.content().registerEntity(type(stage), new EntityRegistration()
				.model(id)
				.texture(SKIN));
		}
	}
}
