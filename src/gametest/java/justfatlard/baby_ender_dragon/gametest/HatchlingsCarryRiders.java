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
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * An unsaddled adolescent sits when its owner reaches for it; a saddled one takes them up and walks
 * where they face while forward is held. A young adult carries them into the air on jump, and hangs
 * there when nothing is held. The keys are the ones the rider's game sends, set on the server as
 * the packet that carries them would set them.
 */
public final class HatchlingsCarryRiders implements FabricClientGameTest {

	private static final Input FORWARD = new Input(true, false, false, false, false, false, false);
	private static final Input JUMP = new Input(false, false, false, false, true, false, false);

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

				check(mount.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(mount.isOrderedToSit() && !player.isPassenger(), "an unsaddled adolescent took a rider rather than sitting");
				mount.mobInteract(player, InteractionHand.MAIN_HAND);

				mount.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				check(mount.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(player.getVehicle() == mount, "a saddled adolescent did not take its owner up");
				check(mount.rider() == player, "the rider is not steering it");
				player.setLastClientInput(FORWARD);
				return mount.position();
			});
			session.waitTicks(10);

			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling mount = (Hatchling) player.getVehicle();
				check(mount != null, "the rider fell off");
				Vec3 facing = Vec3.directionFromRotation(0F, player.getYRot());
				double ahead = mount.position().subtract(start).dot(facing);
				check(ahead > 1.0, "holding forward for half a second carried it " + ahead + " blocks the way its rider faces");
				player.setLastClientInput(Input.EMPTY);
				player.stopRiding();

				Hatchling flyer = Kit.spawn(server.overworld(), Stage.YOUNG_ADULT, mount.blockPosition(), 0, 3);
				flyer.tame(player);
				flyer.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				mount.discard();
				check(flyer.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
				check(player.getVehicle() == flyer, "a saddled young adult did not take its owner up");
				player.setLastClientInput(JUMP);
				return null;
			});
			session.waitTicks(20);

			double height = Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling flyer = (Hatchling) player.getVehicle();
				check(flyer != null, "the rider fell off the young adult");
				check(flyer.isFlying(), "holding jump did not take it into the air");
				check(flyer.getY() > start.y + 1.5, "holding jump for a second lifted it only to " + (flyer.getY() - start.y));
				player.setLastClientInput(Input.EMPTY);
				return flyer.getY();
			});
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
}
