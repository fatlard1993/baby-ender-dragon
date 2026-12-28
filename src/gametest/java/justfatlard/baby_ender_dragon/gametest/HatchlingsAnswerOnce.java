package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A right click, which reaches the server once for each hand, does one thing: with every pair of
 * things in the two hands, crouched or not, on a dragon saddled, hurt and on a lead or not.
 */
public final class HatchlingsAnswerOnce implements FabricClientGameTest {
	private static final Item[] HELD = {Items.AIR, Items.TORCH, Items.SADDLE, Items.COOKED_BEEF, Items.GOLDEN_DANDELION, Items.LEAD, Items.NAME_TAG, Items.SHEARS, Items.IRON_HORSE_ARMOR};

	private record Row(Stage stage, Item main, Item off, boolean crouched, boolean saddled, boolean hurt, boolean led) {}

	@Override
	public void runTest(ClientGameTestContext context) {
		boolean dresses = FabricLoader.getInstance().isModLoaded("better-companions-justfatlard");
		List<String> wrong = new ArrayList<>();
		int[] rows = new int[1];
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kit.command(session, "gamemode survival @a");
			BlockPos at = Kit.ask(session, server -> {
				BlockPos floor = Kit.floor(session, server.overworld(), 6, 9);
				session.player().teleportTo(floor.getX() - 1.5, floor.getY(), floor.getZ() + 0.5);
				return floor;
			});
			session.waitTicks(5);
			for (Stage stage : new Stage[] {Stage.BABY, Stage.ADOLESCENT}) {
				for (Item main : HELD) {
					Kit.ask(session, server -> {
						for (Item off : HELD) {
							for (int flags = 0; flags < 16; flags++) {
								Row row = new Row(stage, main, off, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0);
								if (row.saddled && !stage.rideable()) continue;
								rows[0]++;
								Set<String> did = click(session.player(), at, row);
								String should = should(row, dresses);
								if (!did.equals(Set.of(should))) wrong.add(row + " should " + should + " but did " + did);
							}
						}
						return null;
					});
					session.waitTicks(2);
				}
			}
		});
		check(rows[0] == 81 * 8 + 81 * 16, "clicked only " + rows[0] + " times");
		check(wrong.isEmpty(), wrong.size() + " of " + rows[0] + " clicks: " + String.join("; ", wrong.subList(0, Math.min(12, wrong.size()))));
		Kit.passed("HatchlingsAnswerOnce");
	}

	private static String should(Row row, boolean dresses) {
		if (row.main == Items.IRON_HORSE_ARMOR && dresses) return "dress";
		if (row.main == Items.NAME_TAG) return "name";
		if (row.led) return "let off";
		if (row.main == Items.SHEARS && row.saddled && !row.crouched) return "unsaddle";
		String main = given(row, row.main), off = given(row, row.off);
		if (main != null) return main;
		if (row.saddled && !row.crouched) return "ride";
		return off != null && !row.crouched ? off : "stay";
	}

	private static String given(Row row, Item item) {
		if (item == Items.NAME_TAG) return "name";
		if (item == Items.LEAD) return "lead";
		if (item == Items.GOLDEN_DANDELION) return "lock";
		if (item == Items.COOKED_BEEF && row.hurt) return "feed";
		if (item == Items.SADDLE && !row.saddled && row.stage.rideable()) return "saddle";
		return null;
	}

	private static Set<String> click(ServerPlayer player, BlockPos at, Row row) {
		Hatchling dragon = Kit.spawn(player.level(), row.stage, at, 0, 0);
		dragon.tame(player);
		dragon.breakIn();
		if (row.saddled) dragon.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		if (row.hurt) dragon.setHealth(dragon.getMaxHealth() - 5);
		if (row.led) dragon.setLeashedTo(player, true);
		float health = dragon.getHealth();
		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, stack(row.main));
		player.setItemInHand(InteractionHand.OFF_HAND, stack(row.off));

		for (InteractionHand hand : InteractionHand.values()) {
			player.connection.handleInteract(new ServerboundInteractPacket(dragon.getId(), hand, Vec3.ZERO, row.crouched));
		}

		Set<String> did = new TreeSet<>();
		if (dragon.isOrderedToSit()) did.add("stay");
		if (player.getVehicle() == dragon) did.add("ride");
		if (dragon.isSaddled() != row.saddled) did.add(row.saddled ? "unsaddle" : "saddle");
		if (dragon.getHealth() != health) did.add("feed");
		if (dragon.isLocked()) did.add("lock");
		if (dragon.hasCustomName()) did.add("name");
		if (dragon.isLeashed() != row.led) did.add(row.led ? "let off" : "lead");
		if (!dragon.getItemBySlot(EquipmentSlot.BODY).isEmpty()) did.add("dress");
		player.stopRiding();
		player.setShiftKeyDown(false);
		if (dragon.isLeashed()) dragon.removeLeash();
		dragon.discard();
		return did;
	}

	private static ItemStack stack(Item item) {
		if (item == Items.AIR) return ItemStack.EMPTY;
		ItemStack stack = new ItemStack(item);
		if (item == Items.NAME_TAG) stack.set(DataComponents.CUSTOM_NAME, Component.literal("Smoulder"));
		return stack;
	}
}
