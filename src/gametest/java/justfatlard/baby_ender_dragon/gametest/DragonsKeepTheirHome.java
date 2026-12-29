package justfatlard.baby_ender_dragon.gametest;

import java.lang.reflect.Field;

import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * A raised dragon's home outlasts a restart, and the ring it flies round is about its home, not
 * about the middle of the world. One saved with no home takes the place it was in.
 */
public final class DragonsKeepTheirHome implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos home = new BlockPos(900, 70, -700);
				EnderDragon raised = dragon(level);
				raised.snapTo(home.getX() + 30.5, 90, home.getZ() + 0.5, 0F, 0F);
				raised.setFightOrigin(home);

				CompoundTag saved = saved(level, raised);
				EnderDragon back = loaded(level, saved);
				check(back.getFightOrigin().equals(home), "after a restart the dragon's home is " + back.getFightOrigin() + ", not " + home);
				ringed(back, home);

				raised.setFightOrigin(BlockPos.ZERO);
				EnderDragon older = loaded(level, saved(level, raised));
				check(older.getFightOrigin().equals(raised.blockPosition()), "a dragon saved with no home has it at " + older.getFightOrigin());
				ringed(older, raised.blockPosition());
				return null;
			});
		});
		Kit.passed("DragonsKeepTheirHome");
	}

	private static EnderDragon dragon(ServerLevel level) {
		EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(level, EntitySpawnReason.COMMAND);
		check(dragon != null, "could not create a dragon");
		return dragon;
	}

	private static CompoundTag saved(ServerLevel level, EnderDragon dragon) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		dragon.saveWithoutId(output);
		return output.buildResult();
	}

	private static EnderDragon loaded(ServerLevel level, CompoundTag saved) {
		EnderDragon dragon = dragon(level);
		dragon.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		return dragon;
	}

	private static void ringed(EnderDragon dragon, BlockPos home) {
		dragon.findClosestNode();
		try {
			Field field = EnderDragon.class.getDeclaredField("nodes");
			field.setAccessible(true);
			for (Node node : (Node[]) field.get(dragon)) {
				double away = Math.hypot(node.x - home.getX(), node.z - home.getZ());
				check(away > 15 && away < 65, "the dragon flies by " + node.x + ", " + node.z + ", which is " + (int) away + " blocks from its home");
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not read where the dragon flies", e);
		}
	}
}
