package justfatlard.baby_ender_dragon.gametest;

import java.util.List;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * A hatchling whose time comes grows into the next stage, still its owner's, at full health. A golden
 * dandelion holds it where it is and a second lets it go. A saddle goes with it from adolescent to
 * young adult, and the young adult grows into the ender dragon, which circles where it grew up. A
 * ridden one neither grows nor takes to anybody until its rider is off. The
 * stages' minutes are skipped by setting each hatchling two seconds short of them.
 */
public final class HatchlingsGrow implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Entity[] riding = new Entity[2];
			Kit.prepare(session);
			BlockPos[] spots = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos at = Kit.floor(session, level, 8, 7);
				BlockPos babyAt = at.offset(-5, 0, -5);
				BlockPos heldAt = at.offset(-5, 0, 5);
				BlockPos saddledAt = at.offset(0, 0, 0);
				BlockPos lastAt = at.offset(5, 0, -5);

				Hatchling baby = tamed(level, Stage.BABY, babyAt, player);
				baby.setHealth(2F);
				almost(baby);

				Hatchling held = tamed(level, Stage.YOUNG, heldAt, player);
				almost(held);
				player.setGameMode(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_DANDELION, 2));
				check(held.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "the golden dandelion was not taken");
				check(held.isLocked(), "the dandelion did not hold the hatchling");
				check(player.getMainHandItem().getCount() == 1, "the dandelion was not used up");

				Hatchling saddled = tamed(level, Stage.ADOLESCENT, saddledAt, player);
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SADDLE));
				// A click, as it arrives from a player's game: the empty hand, then the one with the saddle.
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				saddled.setOrderedToSit(false);
				saddled.mobInteract(player, InteractionHand.MAIN_HAND);
				check(!saddled.isOrderedToSit(), "the adolescent was told to stay by the click that saddled it");
				check(saddled.mobInteract(player, InteractionHand.OFF_HAND).consumesAction(), "the saddle was not taken");
				saddled.setOrderedToSit(true);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_DANDELION));
				check(saddled.isSaddled(), "the adolescent took the saddle but is not saddled");
				player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
				almost(saddled);

				// Wild and ridden, as Follow Me rides one: it neither takes to the player nor grows.
				Hatchling ridden = Kit.spawn(level, Stage.BABY, at.offset(0, 0, 5), 0, 0);
				almost(ridden);
				Chicken rider = EntityTypes.CHICKEN.create(level, EntitySpawnReason.COMMAND);
				rider.snapTo(ridden.position());
				rider.setNoAi(true);
				level.addFreshEntity(rider);
				check(rider.startRiding(ridden, true, false), "the chicken could not get on the hatchling");
				riding[0] = ridden;
				riding[1] = rider;

				return new BlockPos[] {babyAt, heldAt, saddledAt, lastAt};
			});
			session.waitTicks(80);

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				Hatchling young = only(level, spots[0]);
				check(young.stage() == Stage.YOUNG, "a baby whose time came is a " + young.stage());
				check(young.isOwnedBy(player), "the young dragon forgot its owner");
				check(young.getHealth() == young.getMaxHealth(), "a dragon grows up hurt: " + young.getHealth());

				Hatchling held = only(level, spots[1]);
				check(held.stage() == Stage.YOUNG, "a dandelion-held hatchling grew into a " + held.stage());

				Hatchling ridden = (Hatchling) riding[0];
				check(!ridden.isRemoved() && ridden.stage() == Stage.BABY, "a ridden hatchling grew up");
				check(!ridden.isTame(), "a ridden wild hatchling took to the player");
				check(riding[1].getVehicle() == ridden, "the ridden hatchling's rider is off");
				riding[1].discard();

				Hatchling saddled = only(level, spots[2]);
				check(saddled.stage() == Stage.YOUNG_ADULT, "a saddled adolescent grew into a " + saddled.stage());
				check(saddled.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE), "the saddle was lost growing up");

				// Grown on the spot rather than by the clock, which the stages above have shown, and
				// put away in the same tick: a dragon breaks every block its body touches, and given
				// a second would eat the floor out from under the rest of the test.
				Hatchling last = tamed(level, Stage.YOUNG_ADULT, spots[3], player);
				last.growUp(level);
				List<? extends EnderDragon> dragons = level.getEntities(EntityTypes.ENDER_DRAGON, dragon -> true);
				check(dragons.size() == 1, "a young adult grown up made " + dragons.size() + " ender dragons");
				EnderDragon dragon = dragons.getFirst();
				check(dragon.getFightOrigin().equals(spots[3]), "the dragon circles " + dragon.getFightOrigin() + ", not where it grew up");
				check(level.getEntitiesOfClass(Hatchling.class, new AABB(spots[3]).inflate(2)).isEmpty(), "the young adult is still there beside its dragon");
				dragon.discard();

				// Long past the dandelion's cooldown: a second one lets it go.
				check(held.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "the second dandelion was not taken");
				check(!held.isLocked(), "the second dandelion did not let it go");
				player.setGameMode(GameType.CREATIVE);
				return null;
			});
			session.waitTicks(80);

			Kit.ask(session, server -> {
				Hatchling released = only(server.overworld(), spots[1]);
				check(released.stage() == Stage.ADOLESCENT, "a hatchling let go did not grow: it is a " + released.stage());

				// Its time kept counting: with the rider off, it grows.
				check(riding[0].isRemoved(), "a hatchling whose rider got off did not grow up");
				return null;
			});
		});
		Kit.passed("HatchlingsGrow");
	}

	private static Hatchling tamed(ServerLevel level, Stage stage, BlockPos at, ServerPlayer owner) {
		Hatchling hatchling = Kit.spawn(level, stage, at, 0, 0);
		hatchling.tame(owner);
		// Sitting, so it stays on its spot to be found.
		hatchling.setOrderedToSit(true);
		return hatchling;
	}

	private static void almost(Hatchling hatchling) {
		hatchling.setGrown(hatchling.stage().growTicks - 40);
	}

	/** The one tamed there: the wild one, once its rider is off, walks where it likes. */
	private static Hatchling only(ServerLevel level, BlockPos at) {
		List<Hatchling> found = level.getEntitiesOfClass(Hatchling.class, new AABB(at).inflate(2.5), Hatchling::isTame);
		check(found.size() == 1, found.size() + " hatchlings at " + at.toShortString());
		return found.getFirst();
	}
}
