package justfatlard.baby_ender_dragon.gametest;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Hatchlings;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/** What the tests share: a stone floor in the sky, and a way to ask the server things. */
final class Kit {
	private Kit() {}

	static final String MOD_ID = "baby-ender-dragon-justfatlard";

	static void prepare(Smoke.Session session) {
		command(session, "difficulty normal");
		command(session, "gamemode creative @a");
		session.waitTicks(2);
	}

	/** From the server's console: the test player has no permission to run commands. */
	static void command(Smoke.Session session, String command) {
		session.onServer(server -> server.getCommands().performPrefixedCommand(
			server.createCommandSourceStack().withPosition(session.player().position()), command));
	}

	static <T> T ask(Smoke.Session session, Function<MinecraftServer, T> question) {
		AtomicReference<T> answer = new AtomicReference<>();
		session.onServer(server -> answer.set(question.apply(server)));
		return answer.get();
	}

	/**
	 * A floating square of stone two deep, so what is sunk into it still rests on stone, cleared above, {@code east} blocks over and four up from the
	 * player: close enough that the player is who a hatchling takes to. Returns the block a mob
	 * standing on it occupies.
	 */
	static BlockPos floor(Smoke.Session session, ServerLevel level, int east, int half) {
		BlockPos ground = session.player().blockPosition().offset(east, 4, 0);
		for (int dx = -half; dx <= half; dx++) {
			for (int dz = -half; dz <= half; dz++) {
				BlockPos at = ground.offset(dx, 0, dz);
				for (int dy = 1; dy <= 8; dy++) level.setBlockAndUpdate(at.above(dy), Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
			}
		}
		return ground.above();
	}

	static Hatchling spawn(ServerLevel level, Stage stage, BlockPos at, double dx, double dz) {
		Hatchling hatchling = Hatchlings.type(stage).create(level, EntitySpawnReason.COMMAND);
		if (hatchling == null) throw new AssertionError("could not create a " + stage);
		hatchling.snapTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 0F, 0F);
		hatchling.setPersistenceRequired();
		level.addFreshEntity(hatchling);
		return hatchling;
	}

	static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}

	static void passed(String test) {
		System.out.println("[baby-ender-dragon test] PASSED " + test);
	}
}
