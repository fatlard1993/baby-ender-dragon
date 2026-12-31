package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.lang.reflect.Field;
import java.util.List;
import justfatlard.baby_ender_dragon.Breed;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Hatchlings;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.block_tip.Sighted;
import justfatlard.block_tip.api.BlockTipApi;
import justfatlard.pandorical.client.component.TextComponent;
import justfatlard.pandorical.client.hud.HudManager;
import justfatlard.pandorical.client.hud.HudOverlay;
import justfatlard.pandorical.client.renderer.EntityOverlayStore;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Looking at a hatchling of any age, or of another mod's breed, shows its egg for a picture and a meat that mends it. One held
 * by a golden dandelion shows the dandelion, says it won't grow and has a gold bar, until a second one; what it wears stays its saddle.
 */
public final class HatchlingsOnTheCard implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			for (Stage stage : Stage.values()) {
				look(context, session, stage, Breed.ENDER.id(), "minecraft:dragon_egg");
				look(context, session, stage, GravelDragons.ID, "minecraft:gravel");
			}
			held(context, session, Stage.BABY, false);
			held(context, session, Stage.YOUNG_ADULT, true);
		});
		Kit.passed("HatchlingsOnTheCard");
	}

	private static void look(ClientGameTestContext context, Smoke.Session session, Stage stage, Identifier breed, String egg) {
		String what = stage + " of " + breed;
		BlockPos at = Kit.ask(session, server -> {
			BlockPos floor = Kit.floor(session, server.overworld(), 6, 9);
			session.player().teleportTo(floor.getX() - 1.5, floor.getY(), floor.getZ() + 0.5);
			return floor;
		});
		Kit.command(session, "summon baby-ender-dragon-justfatlard:" + stage.id + " " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5) + " {NoAI:1b,breed:\"" + breed + "\"}");
		session.waitTicks(10);
		if (breed.equals(Breed.ENDER.id())) {
			context.waitTicks(10);
			Kit.ask(session, server -> face(session.player()));
			context.waitTicks(10);
			context.takeScreenshot("card-" + stage.id);
		}
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			Hatchling dragon = face(player);
			check(dragon.breed().equals(breed), what + " came out as " + dragon.breed());
			Sighted card = Sighted.inFrontOf(player);
			check(card.nameKey().contains(stage.id), "looking at " + what + " names " + card.nameKey());
			check(card.itemId().equals(egg), what + " is drawn as '" + card.itemId() + "', not its egg, " + egg);
			List<BlockTipApi.Tip> foods = card.details();
			check(!foods.isEmpty(), what + "'s card shows nothing it eats");
			Item food = BuiltInRegistries.ITEM.getValue(Identifier.parse(foods.getFirst().icon()));
			check(new ItemStack(food).is(ItemTags.MEAT), what + "'s card shows it eating " + foods.getFirst().icon());
			dragon.discard();
			return null;
		});
		session.waitTicks(3);
	}

	private static void held(ClientGameTestContext context, Smoke.Session session, Stage stage, boolean saddled) {
		BlockPos at = Kit.ask(session, server -> {
			BlockPos floor = Kit.floor(session, server.overworld(), 6, 9);
			session.player().teleportTo(floor.getX() - 2.5, floor.getY(), floor.getZ() + 0.5);
			return floor;
		});
		Kit.command(session, "summon baby-ender-dragon-justfatlard:" + stage.id + " " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5)
			+ " {NoAI:1b,Rotation:[90f,0f]" + (saddled ? ",equipment:{saddle:{id:\"minecraft:saddle\",count:1}}" : "") + "}");
		session.waitTicks(10);
		for (boolean locked : new boolean[] {true, false}) {
			Kit.ask(session, server -> {
				ServerPlayer player = session.player();
				Hatchling dragon = face(player);
				// As two clicks far enough apart, without waiting out the dandelion's cooldown.
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_DANDELION));
				check(dragon.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && dragon.isLocked() == locked, stage + " did not take the dandelion");
				return null;
			});
			session.waitTicks(50);
			context.takeScreenshot("dandelion-" + stage.id + (locked ? "-held" : "-let-go"));
			Kit.ask(session, server -> {
				face(session.player());
				Sighted card = Sighted.inFrontOf(session.player());
				List<String> lines = card.details().stream().map(BlockTipApi.Tip::line).toList();
				check(lines.contains("Won't grow") == locked, stage + (locked ? " held" : " let go") + " says " + lines);
				check(card.heldYoung() == locked, stage + (locked ? " held shows no" : " let go still shows a") + " dandelion");
				check(card.meter() != null && card.meter().color().equals(locked ? "#FFF2C230" : "#FF5CC23A"), stage + (locked ? " held" : " let go") + " has the bar " + card.meter());
				return null;
			});
			String read = context.computeOnClient(client -> shown());
			check(!read.contains("item.") && read.contains("Won't grow") == locked, stage + (locked ? " held" : " let go") + " reads '" + read + "' on the player's screen");
			int id = Kit.ask(session, server -> face(session.player()).getId());
			Identifier wears = context.computeOnClient(client -> EntityOverlayStore.get(id));
			Identifier should = saddled ? Hatchlings.SADDLE : null;
			check(java.util.Objects.equals(wears, should), stage + (locked ? " held" : " let go") + " is drawn wearing " + wears);
		}
		Kit.ask(session, server -> {
			face(session.player()).discard();
			return null;
		});
		session.waitTicks(3);
	}

	/** The card's second line as it is drawn on this player's screen. */
	private static String shown() {
		HudOverlay card = HudManager.getActiveOverlays().get("block-tip:tip");
		if (card == null) return "no card";
		try {
			Field words = TextComponent.class.getDeclaredField("displayText");
			words.setAccessible(true);
			return (String) words.get(card.componentIndex.get("detail"));
		} catch (ReflectiveOperationException moved) {
			throw new AssertionError(moved);
		}
	}

	private static Hatchling face(ServerPlayer player) {
		Hatchling dragon = player.level().getEntitiesOfClass(Hatchling.class, player.getBoundingBox().inflate(8)).getFirst();
		player.lookAt(EntityAnchorArgument.Anchor.EYES, dragon.getBoundingBox().getCenter());
		return dragon;
	}
}
