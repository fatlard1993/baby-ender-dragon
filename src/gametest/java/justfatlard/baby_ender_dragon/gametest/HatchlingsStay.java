package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Told to stay and to come again by real clicks, which reach the server once for each hand: each
 * click changes it once, before a ride and after one, and getting on does not leave it told to stay.
 */
public final class HatchlingsStay implements FabricClientGameTest {
	private static Hatchling dragon;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			for (Stage stage : new Stage[] {Stage.ADOLESCENT, Stage.YOUNG_ADULT}) {
				Kit.ask(session, server -> {
					ServerPlayer player = session.player();
					player.getInventory().clearContent();
					BlockPos at = Kit.floor(session, server.overworld(), 6, 9);
					dragon = Kit.spawn(server.overworld(), stage, at, 0, 0);
					dragon.tame(player);
					dragon.breakIn();
					player.teleportTo(at.getX() - 2.5, at.getY(), at.getZ() + 0.5);
					return null;
				});
				click(context, session, dragon, false);
				told(session, stage, "an unsaddled one's click", true);
				click(context, session, dragon, false);
				told(session, stage, "an unsaddled one's second click", false);

				Kit.ask(session, server -> {
					dragon.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
					return null;
				});
				click(context, session, dragon, true);
				told(session, stage, "a crouched click before the ride", true);
				click(context, session, dragon, false);
				Kit.ask(session, server -> {
					check(session.player().getVehicle() == dragon, stage + " did not take its owner up");
					return null;
				});
				told(session, stage, "getting on", false);
				context.getInput().holdKeyFor(options -> options.keyShift, 5);
				session.waitTicks(10);
				Kit.ask(session, server -> {
					check(!session.player().isPassenger(), "crouching did not get off " + stage);
					BlockPos at = dragon.blockPosition();
					session.player().teleportTo(at.getX() - 2.5, at.getY(), at.getZ() + 0.5);
					return null;
				});
				for (int click = 1; click <= 4; click++) {
					click(context, session, dragon, true);
					told(session, stage, "crouched click " + click + " after the ride", click % 2 == 1);
				}
				Kit.ask(session, server -> {
					dragon.discard();
					return null;
				});
				session.waitTicks(5);
			}
		});
		Kit.passed("HatchlingsStay");
	}

	/**
	 * A right click as a player without the mod sends it. Their game does not know the dragon
	 * answers, so the click arrives once for each hand; this one has the mod, and would stop at the first.
	 */
	static void click(ClientGameTestContext context, Smoke.Session session, Hatchling dragon, boolean crouched) {
		if (crouched) context.getInput().holdKey(options -> options.keyShift);
		session.waitTicks(5);
		Kit.ask(session, server -> {
			dragon.getNavigation().stop();
			dragon.setDeltaMovement(0, 0, 0);
			session.player().lookAt(EntityAnchorArgument.Anchor.EYES, dragon.getBoundingBox().getCenter());
			return null;
		});
		session.waitTicks(4);
		check(context.computeOnClient(client -> client.hitResult instanceof EntityHitResult), "the player is not looking at the dragon");
		context.runOnClient(client -> {
			for (InteractionHand hand : InteractionHand.values()) {
				client.getConnection().send(new ServerboundInteractPacket(dragon.getId(), hand,
					client.hitResult.getLocation().subtract(((EntityHitResult) client.hitResult).getEntity().position()), crouched));
			}
		});
		session.waitTicks(6);
		if (crouched) context.getInput().releaseKey(options -> options.keyShift);
		session.waitTicks(3);
	}

	private static void told(Smoke.Session session, Stage stage, String after, boolean stay) {
		Kit.ask(session, server -> {
			check(dragon.isOrderedToSit() == stay, stage + ": " + after + " left it told to " + (dragon.isOrderedToSit() ? "stay" : "come") + ", not to " + (stay ? "stay" : "come"));
			return null;
		});
	}
}
