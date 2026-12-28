package justfatlard.baby_ender_dragon.api;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;

/**
 * Dragons another mod adds to the raising: an egg that hatches in lava as the vanilla one does, the
 * skin its hatchlings wear through every stage, and what the last stage grows into.
 *
 * <pre>{@code
 * "entrypoints": { "baby-ender-dragon": ["com.example.mymod.MyDragons"] },
 * "suggests": { "baby-ender-dragon-justfatlard": "*" }
 * }</pre>
 *
 * <p>A breed may have horns or a crest of its own, growing in as it does: ship an entity model for a stage
 * ({@code baby}, {@code young}, {@code adolescent}, {@code young_adult}) as {@link #shape} names it, with the
 * breed's id in its own mod's namespace, holding only {@code add} (see Pandorical's {@code EntityModelApi}).
 * They hang on the stage's own parts, {@code head}, {@code body}, {@code neck0} up and {@code tail0} up. The
 * ender dragon's horns and plates give way to a part named as theirs are: {@code horns} on the head,
 * {@code back} on the body, {@code ridge} on each link of neck and tail. A stage without a model keeps the
 * plain shape.
 *
 * <p>Asked once, as Baby Ender Dragon initialises, which may be before the mod that answers has: name
 * blocks and entity types that exist by then, registered or not. Without Baby Ender Dragon nobody asks,
 * and a class reached only from here is never loaded.
 */
public interface DragonBreeds {
	String ENTRYPOINT = "baby-ender-dragon";

	void register(Registry registry);

	/** The entity model with a breed's own parts for a stage: {@code <namespace>:hatchling/<breed>/<stage>}. */
	static Identifier shape(Identifier breed, String stage) {
		return breed.withPath("hatchling/" + breed.getPath() + "/" + stage);
	}

	interface Registry {
		/**
		 * @param id     saved with every hatchling of the breed, so it can never change
		 * @param egg    a {@link net.minecraft.world.level.block.FallingBlock}, whose own tick is when an egg
		 *               is noticed in lava: extend the vanilla dragon egg's block, and do not replace that tick
		 * @param skin   full texture id, laid out as the ender dragon's is, which every stage's model uses
		 * @param adult  what a young adult of the breed grows into
		 * @param settle given the adult and where it grew up, before it is added to the world
		 */
		<T extends Mob> void add(Identifier id, Block egg, Identifier skin, EntityType<T> adult, BiConsumer<T, BlockPos> settle);
	}
}
