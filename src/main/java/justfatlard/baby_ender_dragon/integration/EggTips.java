package justfatlard.baby_ender_dragon.integration;

import justfatlard.baby_ender_dragon.Breed;
import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.block_tip.api.BlockTipApi;

/** The card of a dragon egg: how long a warming one has to go, with its bar filling, and what a cold one wants. */
public final class EggTips {
	private EggTips() {}

	public static void register() {
		BlockTipApi.describe((level, pos, state, player) -> {
			if (Breed.ofEgg(state) == null) return null;
			int warmth = Incubation.of(level).warmth(pos);
			if (warmth < 0) return "Cold: hatches in lava";
			int left = Incubation.minutesLeft(warmth);
			return "Warming: " + left + (left == 1 ? " minute left" : " minutes left");
		});
		BlockTipApi.growth((level, pos, state, player) -> {
			if (Breed.ofEgg(state) == null) return -1;
			int warmth = Incubation.of(level).warmth(pos);
			return warmth < 0 ? -1 : warmth / (float) Incubation.HATCH_TICKS;
		});
	}
}
