package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.ArrayList;
import java.util.List;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * A dragon big enough to ride comes after its owner on its own legs or wings, not by jumping to them
 * every time it falls a little behind, and when it does jump it lands clear of them and out of
 * their sight, not across their face.
 */
public final class HatchlingsKeepOffTheirOwner implements FabricClientGameTest {
	private static final int HALF = 17;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos middle = Kit.ask(session, server -> Kit.floor(session, server.overworld(), 0, HALF));
			List<String> wrong = new ArrayList<>();
			for (Stage stage : new Stage[] {Stage.ADOLESCENT, Stage.YOUNG_ADULT}) {
				double near = 2 + stage.width * 2;
				Hatchling dragon = Kit.ask(session, server -> {
					// Off to one side and looking across the floor, so there is floor on every side of where it may land.
					session.player().teleportTo(server.overworld(), middle.getX() + 0.5 + HALF - 2, middle.getY(), middle.getZ() + 0.5, java.util.Set.of(), -90F, 0F, true);
					Hatchling one = Kit.spawn(server.overworld(), stage, middle, 0, 0);
					one.tame(session.player());
					return one;
				});
				// Fifteen off: far enough to be followed, and past where the game has a pet jump.
				Vec3[] last = {Kit.ask(session, server -> dragon.position())};
				double[] leap = {0}, off = {99};
				for (int tick = 0; tick < 200 && off[0] > near + 1; tick++) {
					session.waitTicks(1);
					Kit.ask(session, server -> {
						leap[0] = Math.max(leap[0], dragon.position().distanceTo(last[0]));
						last[0] = dragon.position();
						off[0] = dragon.distanceTo(session.player());
						return null;
					});
				}
				System.out.printf("[baby-ender-dragon test] %s from 15 off: came to %.1f, its longest step %.1f%n", stage, off[0], leap[0]);
				if (leap[0] > 3) wrong.add(stage + " jumped to its owner from fifteen blocks off");
				if (off[0] > near + 1) wrong.add(stage + " did not come to its owner: still " + off[0] + " off");

				Kit.ask(session, server -> {
					session.player().teleportTo(server.overworld(), middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, java.util.Set.of(), -90F, 0F, true);
					dragon.setNoAi(true);
					return null;
				});
				session.waitTicks(5);
				Kit.ask(session, server -> {
					double closest = 99, furthest = 0;
					int seen = 0;
					for (int jump = 0; jump < 60; jump++) {
						dragon.snapTo(middle.getX() + 30.5, middle.getY(), middle.getZ() + 0.5, 0F, 0F);
						check(dragon.shouldTryTeleportToOwner(), stage + " left thirty blocks behind does not jump");
						dragon.tryToTeleportToOwner();
						Vec3 from = dragon.position().subtract(session.player().position());
						closest = Math.min(closest, from.horizontalDistance());
						furthest = Math.max(furthest, from.horizontalDistance());
						// They look east.
						if (from.x > 0) seen++;
					}
					System.out.printf("[baby-ender-dragon test] %s jumping: lands %.1f to %.1f off, %d of 60 in front%n", stage, closest, furthest, seen);
					if (closest < near) wrong.add(stage + " landed " + closest + " from its owner");
					if (furthest > near + 6) wrong.add(stage + " landed " + furthest + " from its owner");
					if (seen > 0) wrong.add(stage + " landed in front of its owner " + seen + " times of 60, with room behind");
					dragon.discard();
					return null;
				});
			}
			check(wrong.isEmpty(), String.join("; ", wrong));
		});
		Kit.passed("HatchlingsKeepOffTheirOwner");
	}
}
