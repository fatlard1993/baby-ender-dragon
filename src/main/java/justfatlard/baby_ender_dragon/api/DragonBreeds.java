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
 * <p>Asked once, as Baby Ender Dragon initialises, which may be before the mod that answers has: name
 * blocks and entity types that exist by then, registered or not. Without Baby Ender Dragon nobody asks,
 * and a class reached only from here is never loaded.
 */
public interface DragonBreeds {
	String ENTRYPOINT = "baby-ender-dragon";

	void register(Registry registry);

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
