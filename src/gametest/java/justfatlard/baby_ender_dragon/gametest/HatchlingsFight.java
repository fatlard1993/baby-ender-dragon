package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.ArrayList;
import java.util.List;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Hatchlings;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * At every stage it goes for what its owner hits and for what hits its owner, and one with its owner
 * on its back bites what they hit from there.
 */
public final class HatchlingsFight implements FabricClientGameTest {
	private static Hatchling dragon;
	private static Zombie zombie;

	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> wrong = new ArrayList<>();
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kit.command(session, "gamemode survival @a");
			for (Stage stage : Stage.values()) {
				fight(session, stage, "what its owner hit", false, true, wrong);
				fight(session, stage, "what hit its owner", false, false, wrong);
				if (stage.rideable()) fight(session, stage, "what its rider hit", true, true, wrong);
			}
			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling mine = Hatchlings.type(Stage.YOUNG).create(server.overworld(), EntitySpawnReason.COMMAND);
				Hatchling theirs = Hatchlings.type(Stage.BABY).create(server.overworld(), EntitySpawnReason.COMMAND);
				mine.tame(player);
				if (!mine.wantsToAttack(theirs, player)) wrong.add("a dragon will not fight a wild one");
				theirs.setTame(true, false);
				if (mine.wantsToAttack(theirs, player)) wrong.add("a dragon goes for somebody else's dragon");
				if (mine.wantsToAttack(EntityTypes.CREEPER.create(server.overworld(), EntitySpawnReason.COMMAND), player)) wrong.add("a dragon goes for a creeper");
				return null;
			});
		});
		check(wrong.isEmpty(), String.join("; ", wrong));
		Kit.passed("HatchlingsFight");
	}

	private static void fight(Smoke.Session session, Stage stage, String what, boolean ridden, boolean ownerStrikes, List<String> wrong) {
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			BlockPos at = Kit.floor(session, server.overworld(), 0, 12);
			player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			player.setHealth(player.getMaxHealth());
			dragon = Kit.spawn(server.overworld(), stage, at, ridden ? 0 : -3, 0);
			dragon.tame(player);
			dragon.breakIn();
			zombie = EntityTypes.ZOMBIE.create(server.overworld(), EntitySpawnReason.COMMAND);
			zombie.setNoAi(true);
			zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
			zombie.setHealth(500);
			zombie.snapTo(at.getX() + (ridden ? 2.2 : 3.5), at.getY(), at.getZ() + 0.5, 0F, 0F);
			server.overworld().addFreshEntity(zombie);
			if (ridden) {
				dragon.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				dragon.interact(player, InteractionHand.MAIN_HAND, net.minecraft.world.phys.Vec3.ZERO);
				dragon.interact(player, InteractionHand.OFF_HAND, net.minecraft.world.phys.Vec3.ZERO);
			}
			return null;
		});
		session.waitTicks(20);
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			if (ownerStrikes) player.attack(zombie);
			else zombie.doHurtTarget(server.overworld(), player);
			return null;
		});
		boolean bit = false;
		for (int tick = 0; tick < 200 && !bit; tick += 5) {
			session.waitTicks(5);
			bit = Kit.ask(session, server -> zombie.getLastHurtByMob() == dragon);
		}
		String state = Kit.ask(session, server -> {
			String now = "target " + dragon.getTarget() + ", " + dragon.distanceTo(zombie) + " blocks off, told to " + (dragon.isOrderedToSit() ? "stay" : "come")
				+ ", owner struck by " + session.player().getLastHurtByMob() + ", struck " + session.player().getLastHurtMob();
			session.player().stopRiding();
			dragon.discard();
			zombie.discard();
			return now;
		});
		if (!stage.fights()) {
			if (bit) wrong.add(stage + " ran into a fight with " + what);
		} else if (!bit) wrong.add(stage + " never bit " + what + " (" + state + ")");
		session.waitTicks(5);
	}
}
