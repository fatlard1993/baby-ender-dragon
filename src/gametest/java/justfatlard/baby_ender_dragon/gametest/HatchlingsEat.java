package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Meat clicked onto a hurt dragon heals it and does nothing else, a whole one is not fed, and a
 * saddle clicked on is worn without its owner climbing up in the same click.
 */
public final class HatchlingsEat implements FabricClientGameTest {
	private static Hatchling dragon;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kit.command(session, "gamemode survival @a");
			for (Stage stage : Stage.values()) {
				Kit.ask(session, server -> {
					ServerPlayer player = session.player();
					player.getInventory().clearContent();
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF, 5));
					BlockPos at = Kit.floor(session, server.overworld(), 6, 9);
					dragon = Kit.spawn(server.overworld(), stage, at, 0, 0);
					dragon.tame(player);
					dragon.breakIn();
					dragon.setHealth(dragon.getMaxHealth() - 5);
					player.teleportTo(at.getX() - 1.5, at.getY(), at.getZ() + 0.5);
					return null;
				});
				HatchlingsStay.click(context, session, dragon, false);
				Kit.ask(session, server -> {
					int left = session.player().getMainHandItem().getCount();
					check(dragon.getHealth() == dragon.getMaxHealth() && left == 4,
						stage + ", hurt by 5 and fed a steak, is at " + dragon.getHealth() + " of " + dragon.getMaxHealth() + " with " + left + " of 5 steaks left");
					check(!dragon.isOrderedToSit(), stage + " was told to stay by being fed");
					return null;
				});
				HatchlingsStay.click(context, session, dragon, false);
				Kit.ask(session, server -> {
					check(session.player().getMainHandItem().getCount() == 4, stage + ", whole, was fed a steak");
					dragon.setOrderedToSit(false);
					dragon.setInSittingPose(false);
					session.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
					return null;
				});
				if (stage.rideable()) {
					HatchlingsStay.click(context, session, dragon, false);
					Kit.ask(session, server -> {
						check(dragon.isSaddled(), stage + " did not take the saddle");
						check(!session.player().isPassenger() && !dragon.isOrderedToSit(), stage + " took more than the saddle from the click that put it on");
						return null;
					});
				}
				Kit.ask(session, server -> {
					dragon.discard();
					return null;
				});
				session.waitTicks(5);
			}
		});
		Kit.passed("HatchlingsEat");
	}
}
