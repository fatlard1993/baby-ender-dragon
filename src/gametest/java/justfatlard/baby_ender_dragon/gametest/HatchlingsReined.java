package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.MountPolicy;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Where horses are steered by the strafe keys, so is a dragon, on foot and in the air: the keys turn
 * it, looking about does not, forward goes the way it faces, and it does not sidle. Looking down
 * and going forward still brings a flying one down.
 */
public final class HatchlingsReined implements FabricClientGameTest {
	private static Hatchling dragon;

	private record Now(Vec3 at, float heading, float look) {}

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			boolean was = MountPolicy.freeLook();
			PandoricalApi.mounts().freeLook(true);
			try {
				for (Stage stage : new Stage[] {Stage.ADOLESCENT, Stage.YOUNG_ADULT}) ride(context, session, stage);
			} finally {
				PandoricalApi.mounts().freeLook(was);
			}
		});
		Kit.passed("HatchlingsReined");
	}

	private static void ride(ClientGameTestContext context, Smoke.Session session, Stage stage) {
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			BlockPos at = Kit.floor(session, server.overworld(), 0, 14);
			player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			dragon = Kit.spawn(server.overworld(), stage, at, 0, 0);
			dragon.tame(player);
			dragon.breakIn();
			dragon.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			check(player.startRiding(dragon), stage + " did not take its owner up");
			return null;
		});
		session.waitTicks(5);
		steer(context, session, stage + " on foot");
		if (stage.flies()) {
			hold(context, session, options -> options.keyJump, 20);
			Kit.ask(session, server -> {
				check(dragon.isFlying(), "holding jump did not take it into the air");
				return null;
			});
			steer(context, session, stage + " in the air");
			Now high = now(session);
			look(context, 0F, 50F);
			hold(context, session, options -> options.keyUp, 10);
			Now low = now(session);
			check(low.at.y < high.at.y - 1, "looking down and going forward took it from " + high.at.y + " to " + low.at.y);
		}
		Kit.ask(session, server -> {
			session.player().stopRiding();
			dragon.discard();
			return null;
		});
		session.waitTicks(5);
	}

	private static void steer(ClientGameTestContext context, Smoke.Session session, String what) {
		Now start = now(session);
		look(context, start.heading + 90F, 0F);
		session.waitTicks(10);
		Now looked = now(session);
		check(Math.abs(Mth.wrapDegrees(looked.heading - start.heading)) < 1, what + ": looking aside turned it by " + Mth.wrapDegrees(looked.heading - start.heading));

		hold(context, session, options -> options.keyUp, 10);
		Now ahead = now(session);
		along(what + ": forward", looked, ahead);

		hold(context, session, options -> options.keyRight, 6);
		Now right = now(session);
		float turned = Mth.wrapDegrees(right.heading - ahead.heading);
		check(turned > 30 && turned < 100, what + ": holding right turned it " + turned + " degrees to the right");
		session.waitTicks(20);
		hold(context, session, options -> options.keyLeft, 6);
		float back = Mth.wrapDegrees(now(session).heading - right.heading);
		check(back < -30 && back > -100, what + ": holding left turned it " + back + " degrees to the right");
		Now settled = now(session);
		hold(context, session, options -> options.keyLeft, 3);
		check(now(session).at.subtract(settled.at).horizontalDistance() < 0.6, what + ": holding left moved it " + now(session).at.subtract(settled.at));
		check(Math.abs(Mth.wrapDegrees(now(session).look - looked.look)) < 1, what + ": steering turned its rider's look from " + looked.look + " to " + now(session).look);
	}

	/** Went the way it faces, which is a quarter turn from the way its rider looks. */
	private static void along(String what, Now from, Now to) {
		Vec3 went = to.at.subtract(from.at);
		double ahead = went.dot(Vec3.directionFromRotation(0F, from.heading)), aside = went.dot(Vec3.directionFromRotation(0F, from.heading + 90F));
		check(ahead > 1 && Math.abs(aside) < 0.3, what + " took it " + ahead + " ahead and " + aside + " aside");
	}

	private static Now now(Smoke.Session session) {
		return Kit.ask(session, server -> new Now(dragon.position(), dragon.getYRot(), session.player().getYRot()));
	}

	private static void look(ClientGameTestContext context, float yaw, float pitch) {
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		});
	}

	private static void hold(ClientGameTestContext context, Smoke.Session session, java.util.function.Function<Options, KeyMapping> key, int ticks) {
		context.getInput().holdKey(key);
		session.waitTicks(ticks);
		context.getInput().releaseKey(key);
		session.waitTicks(3);
	}
}
