package justfatlard.baby_ender_dragon.integration;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.block_tip.api.BlockTipApi;

/** The card of a hatchling: how far through its stage it is, as a green bar, or a gold one while a golden dandelion holds it there. */
public final class HatchlingTips {
	private HatchlingTips() {}

	/** The colour the card fills for a growing crop. */
	private static final String GROWING = "#FF5CC23A";
	private static final String HELD = "#FFF2C230";

	public static void register() {
		try {
			BlockTipApi.heldYoung(entity -> entity instanceof Hatchling dragon && dragon.isLocked());
		} catch (LinkageError older) {
			BlockTipApi.describeEntity((entity, player) -> entity instanceof Hatchling dragon && dragon.isLocked() ? "Won't grow" : null);
		}
		BlockTipApi.meterEntity((entity, player) -> entity instanceof Hatchling dragon
			? new BlockTipApi.Meter(dragon.grownFraction(), dragon.isLocked() ? HELD : GROWING) : null);
	}
}
