package justfatlard.baby_ender_dragon.gametest;

import java.util.List;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * An egg placed beside lava starts warming, and one on dry stone does not. Warm long enough, it
 * hatches a baby that belongs to the player standing by; one whose lava is taken away goes cold.
 * The twenty minutes are skipped by setting an egg two seconds short of them. Every egg and every lava
 * block sits in a pit in the floor, so the lava cannot flow to an egg it was not put beside.
 */
public final class EggsHatchInLava implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos[] eggs = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				// Sunk into the floor, egg and lava both, so no lava flows anywhere it was not put.
				BlockPos at = Kit.floor(session, level, 6, 5).below();
				BlockPos warm = at.offset(-2, 0, 0);
				level.setBlockAndUpdate(warm.east(), Blocks.LAVA.defaultBlockState());
				level.setBlockAndUpdate(warm, Blocks.DRAGON_EGG.defaultBlockState());
				BlockPos dry = at.offset(2, 0, 2);
				level.setBlockAndUpdate(dry, Blocks.DRAGON_EGG.defaultBlockState());
				BlockPos cooled = at.offset(2, 0, -2);
				level.setBlockAndUpdate(cooled, Blocks.DRAGON_EGG.defaultBlockState());
				// Lava poured in beside an egg already there: the egg is ticked for its new neighbour.
				level.setBlockAndUpdate(cooled.west(), Blocks.LAVA.defaultBlockState());
				return new BlockPos[] {warm, dry, cooled};
			});
			session.waitTicks(20);

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				Incubation incubation = Incubation.of(level);
				check(incubation.warmth(eggs[0]) >= 0, "an egg placed beside lava is not warming");
				check(incubation.warmth(eggs[1]) < 0, "an egg on dry stone is warming");
				check(incubation.warmth(eggs[2]) >= 0, "an egg that had lava poured beside it is not warming");
				incubation.setWarmth(eggs[0], Incubation.HATCH_TICKS - 40);
				level.setBlockAndUpdate(eggs[2].west(), Blocks.STONE.defaultBlockState());
				return null;
			});
			session.waitTicks(80);

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				Incubation incubation = Incubation.of(level);
				check(!level.getBlockState(eggs[0]).is(Blocks.DRAGON_EGG), "a warm egg did not hatch");
				// As far as it can have walked to its owner by now, and over the other two eggs as well.
				List<Hatchling> babies = level.getEntitiesOfClass(Hatchling.class, new AABB(eggs[0]).inflate(16));
				check(babies.size() == 1, "the egg hatched " + babies.size() + " hatchlings");
				Hatchling baby = babies.getFirst();
				check(baby.stage() == Stage.BABY, "the egg hatched a " + baby.stage());
				check(baby.isOwnedBy(session.player()), "the baby does not belong to the player who stood by");
				check(baby.fireImmune(), "a baby born in lava can burn");
				check(incubation.warmth(eggs[2]) < 0, "an egg whose lava was taken away is still warming");
				check(level.getBlockState(eggs[2]).is(Blocks.DRAGON_EGG), "the cooled egg went somewhere");
				return null;
			});
		});
		Kit.passed("EggsHatchInLava");
	}
}
