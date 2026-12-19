package justfatlard.baby_ender_dragon.gametest;

import java.util.UUID;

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

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * A saddled hatchling nobody has ridden throws its owner at the end of its first wild ride, and
 * takes them a little better each time, until within five rides it is broken in for good.
 */
public final class HatchlingsBuck implements FabricClientGameTest {

	private static final int MOST_RIDES = 5;
	private static final int LONGEST_RIDE = 80;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos centre = Kit.ask(session, server -> Kit.floor(session, server.overworld(), 14, 12));
			UUID id = Kit.ask(session, server -> {
				Hatchling mount = Kit.spawn(server.overworld(), Stage.ADOLESCENT, centre, 0, 0);
				mount.tame(session.player());
				mount.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				return mount.getUUID();
			});

			int rides = 0;
			boolean broken = false;
			while (!broken && rides < MOST_RIDES) {
				rides++;
				int ride = rides;
				Kit.ask(session, server -> {
					ServerPlayer player = session.player();
					Hatchling mount = the(server.overworld(), id);
					mount.snapTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, 0F, 0F);
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					check(mount.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "its owner's hand was refused");
					check(player.getVehicle() == mount, "ride " + ride + ": it did not take its owner up");
					check(mount.isBucking(), "ride " + ride + ": an unbroken hatchling took its rider calmly");
					return null;
				});
				session.waitTicks(LONGEST_RIDE + 5);
				broken = Kit.ask(session, server -> {
					ServerPlayer player = session.player();
					Hatchling mount = the(server.overworld(), id);
					check(!mount.isBucking(), "ride " + ride + " has not ended");
					if (ride == 1) {
						check(!mount.isBroken(), "the first ride broke it in");
						check(player.getVehicle() == null, "the first ride did not throw its rider");
						check(mount.temper() > 0, "being ridden did not get it any more used to it");
					}
					if (mount.isBroken()) check(player.getVehicle() == mount, "broken in, it threw its rider anyway");
					else check(player.getVehicle() == null, "ride " + ride + " ended unbroken with its rider still on");
					return mount.isBroken();
				});
			}
			check(broken, "five rides did not break it in");
			Kit.ask(session, server -> {
				session.player().stopRiding();
				the(server.overworld(), id).discard();
				return null;
			});
			Kit.passed("HatchlingsBuck after " + rides + " rides");
		});
	}

	/** By name, not place: a wild ride can carry it anywhere. */
	private static Hatchling the(ServerLevel level, UUID id) {
		check(level.getEntity(id) instanceof Hatchling, "the hatchling is gone");
		return (Hatchling) level.getEntity(id);
	}
}
