package justfatlard.baby_ender_dragon.gametest;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * An unsaddled adolescent sits when its owner reaches for it; a saddled one, broken in, takes them up and walks
 * where they face while forward is held. A young adult carries them into the air on jump, and hangs
 * there when nothing is held. The keys are pressed on the rider's own game, so what steers is what
 * its client sends, and its client is checked to see itself carried along.
 */
public final class HatchlingsCarryRiders implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Vec3 start = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos at = Kit.floor(session, level, 6, 9);
				Hatchling mount = Kit.spawn(level, Stage.ADOLESCENT, at, 0, 0);
				mount.tame(player);
				mount.breakIn();

				check(mount.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(mount.isOrderedToSit() && !player.isPassenger(), "an unsaddled adolescent took a rider rather than sitting");
				mount.mobInteract(player, InteractionHand.MAIN_HAND);

				mount.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				check(mount.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(player.getVehicle() == mount, "a saddled adolescent did not take its owner up");
				check(mount.rider() == player, "the rider is not steering it");
				return mount.position();
			});
			session.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUp);
			session.waitTicks(10);
			context.getInput().releaseKey(options -> options.keyUp);

			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling mount = (Hatchling) player.getVehicle();
				check(mount != null, "the rider fell off");
				Vec3 facing = Vec3.directionFromRotation(0F, player.getYRot());
				double ahead = mount.position().subtract(start).dot(facing);
				check(ahead > 1.0, "holding forward for half a second carried it " + ahead + " blocks the way its rider faces");
				return null;
			});
			seesItselfCarried(context, session);

			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling mount = (Hatchling) player.getVehicle();
				player.stopRiding();
				Hatchling flyer = Kit.spawn(server.overworld(), Stage.YOUNG_ADULT, mount.blockPosition(), 0, 3);
				flyer.tame(player);
				flyer.breakIn();
				flyer.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				mount.discard();
				check(flyer.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(player.getVehicle() == flyer, "a saddled young adult did not take its owner up");
				return null;
			});
			session.waitTicks(5);
			context.getInput().holdKey(options -> options.keyJump);
			session.waitTicks(20);
			context.getInput().releaseKey(options -> options.keyJump);

			double height = Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling flyer = (Hatchling) player.getVehicle();
				check(flyer != null, "the rider fell off the young adult");
				check(flyer.isFlying(), "holding jump did not take it into the air");
				check(flyer.getY() > start.y + 1.5, "holding jump for a second lifted it only to " + (flyer.getY() - start.y));
				return flyer.getY();
			});
			seesItselfCarried(context, session);
			session.waitTicks(30);

			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling flyer = (Hatchling) player.getVehicle();
				check(flyer != null && flyer.isFlying(), "let go of, it came down rather than hanging in the air");
				check(Math.abs(flyer.getY() - height) < 2.5, "let go of, it drifted from " + height + " to " + flyer.getY());
				player.stopRiding();
				flyer.discard();
				return null;
			});
		});
		Kit.passed("HatchlingsCarryRiders");
	}

	/** The rider's own game has its mount where the server does, not left behind where it got on. */
	private static void seesItselfCarried(ClientGameTestContext context, Smoke.Session session) {
		Vec3 seat = Kit.ask(session, server -> session.player().getVehicle().position());
		session.waitTicks(3);
		Vec3 seen = context.computeOnClient(client -> {
			check(client.player.getVehicle() != null, "the rider's game does not think it is riding");
			return client.player.getVehicle().position();
		});
		check(seen.distanceTo(seat) < 1.5, "the rider's game sees its mount at " + seen + ", the server has it at " + seat);
	}
}
