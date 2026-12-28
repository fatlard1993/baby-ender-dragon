package justfatlard.baby_ender_dragon.gametest;

import java.util.List;

import justfatlard.baby_ender_dragon.Breed;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.baby_ender_dragon.api.DragonBreeds;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * Another mod's egg hatches its own breed, which stays that breed through every stage, in the shape its mod ships for it, with a save and
 * a load at each, and grows into that breed's adult where it stood. The vanilla egg beside it still
 * hatches an ender dragon, saved exactly as one always was. One whose mod is away waits at the last
 * stage and is still itself.
 */
public final class BreedsStayTheirOwn implements FabricClientGameTest {
	private static final Identifier OWN_SHAPE = Identifier.fromNamespaceAndPath(Kit.MOD_ID, "own_shape");

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos[] eggs = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 8, 6).below();
				BlockPos other = at.offset(-3, 0, 0);
				BlockPos vanilla = at.offset(3, 0, 0);
				inLava(level, other, Blocks.GRAVEL);
				inLava(level, vanilla, Blocks.DRAGON_EGG);
				return new BlockPos[] {other, vanilla};
			});
			session.waitTicks(20);
			Kit.ask(session, server -> {
				Incubation incubation = Incubation.of(server.overworld());
				for (BlockPos egg : eggs) {
					check(incubation.warmth(egg) >= 0, "the " + server.overworld().getBlockState(egg) + " is not warming");
					incubation.setWarmth(egg, Incubation.HATCH_TICKS - 20);
				}
				return null;
			});
			session.waitTicks(60);

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				List<Hatchling> hatched = level.getEntitiesOfClass(Hatchling.class, new AABB(eggs[0]).minmax(new AABB(eggs[1])).inflate(12));
				check(hatched.size() == 2, "two eggs hatched " + hatched);
				raise(level, only(hatched, GravelDragons.ID), GravelDragons.ID, EntityTypes.PHANTOM);
				raise(level, only(hatched, Breed.ENDER.id()), Breed.ENDER.id(), EntityTypes.ENDER_DRAGON);
				orphan(level, eggs[0].above());
				return null;
			});
		});
		Kit.passed("BreedsStayTheirOwn");
	}

	private static void inLava(ServerLevel level, BlockPos egg, Block block) {
		level.setBlockAndUpdate(egg.east(), Blocks.LAVA.defaultBlockState());
		level.setBlockAndUpdate(egg, block.defaultBlockState());
	}

	/** By breed and not by place: they walk off towards the player as soon as they are out. */
	private static Hatchling only(List<Hatchling> hatched, Identifier breed) {
		List<Hatchling> found = hatched.stream().filter(hatchling -> hatchling.breed().equals(breed)).toList();
		check(found.size() == 1, found.size() + " of the hatchlings are " + breed);
		return found.getFirst();
	}

	private static void raise(ServerLevel level, Hatchling hatchling, Identifier breed, EntityType<?> adult) {
		boolean ender = breed.equals(Breed.ENDER.id());
		for (Stage stage : Stage.values()) {
			check(hatchling.stage() == stage, "expected a " + stage + ", not a " + hatchling.stage());
			check(hatchling.breed().equals(breed), "a " + breed + " is a " + hatchling.breed() + " as a " + stage);
			CompoundTag saved = save(hatchling);
			check(saved.contains("breed") != ender, "a " + breed + " was saved as " + saved);
			hatchling = load(level, hatchling, saved);
			check(hatchling.breed().equals(breed), "a " + breed + " was loaded as a " + hatchling.breed() + " as a " + stage);
			hatchling.aiStep();
			check((PandoricalApi.entityModels().get(hatchling) == null) == ender, "a loaded " + breed + " " + stage + " is in the wrong skin");
			// The tests' breed ships parts of its own for a baby and for no other stage.
			if (!ender) check(PandoricalApi.entityModels().get(hatchling).equals(stage == Stage.BABY ? DragonBreeds.shape(breed, stage.id) : OWN_SHAPE),
				"a " + breed + " " + stage + " has the shape " + PandoricalApi.entityModels().get(hatchling));
			BlockPos home = hatchling.blockPosition();
			hatchling.growUp(level);
			if (stage.next() != null) {
				AABB there = new AABB(home).inflate(1);
				hatchling = level.getEntitiesOfClass(Hatchling.class, there, grown -> grown.stage() == stage.next() && grown.breed().equals(breed)).getFirst();
				continue;
			}
			List<? extends Entity> adults = level.getEntities(adult, grown -> true);
			check(adults.size() == 1, "a grown " + breed + " made " + adults.size() + " of " + EntityType.getKey(adult));
			if (!ender) {
				check(adults.getFirst().entityTags().contains(GravelDragons.SETTLED), "the adult was never told where it grew up");
				check(home.equals(GravelDragons.settledAt), "the adult was settled at " + GravelDragons.settledAt + ", not " + home);
			}
			adults.getFirst().discard();
		}
	}

	private static void orphan(ServerLevel level, BlockPos at) {
		Hatchling hatchling = Kit.spawn(level, Stage.YOUNG_ADULT, at, 0, 0);
		CompoundTag saved = save(hatchling);
		saved.putString("breed", "gone:elsewhere");
		hatchling = load(level, hatchling, saved);
		hatchling.growUp(level);
		check(!hatchling.isRemoved(), "a dragon whose mod is away grew into something");
		check(save(hatchling).getStringOr("breed", "").equals("gone:elsewhere"), "a dragon whose mod is away forgot what it is");
		hatchling.discard();
	}

	private static CompoundTag save(Hatchling hatchling) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, hatchling.registryAccess());
		hatchling.saveWithoutId(output);
		return output.buildResult();
	}

	/** A new entity read from the save, in the old one's place, as a chunk loading makes one. */
	private static Hatchling load(ServerLevel level, Hatchling old, CompoundTag saved) {
		Hatchling loaded = (Hatchling) old.getType().create(level, EntitySpawnReason.LOAD);
		old.discard();
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		check(level.addFreshEntity(loaded), "the loaded hatchling was not added");
		return loaded;
	}
}
