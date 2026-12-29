package justfatlard.baby_ender_dragon;

import org.jspecify.annotations.Nullable;

/**
 * The four stages a hatchling grows through, each its own entity type, and what comes after them:
 * the ender dragon itself.
 *
 * <p>Each stage is sized after a vanilla animal of about its bulk, so its hitbox and its model agree
 * with what a player expects to bump into: a chicken, a wolf, a horse, a ravager. Time is counted only
 * while the hatchling is loaded and not held by a golden dandelion.
 */
public enum Stage {
	BABY("baby", 0.4F, 0.7F, 8, 2, 0.25, minutes(20), Ride.NONE, 2.0F),
	YOUNG("young", 0.6F, 0.85F, 20, 4, 0.3, minutes(20), Ride.NONE, 1.7F),
	ADOLESCENT("adolescent", 1.3965F, 1.6F, 40, 6, 0.3, minutes(40), Ride.WALKS, 1.4F),
	YOUNG_ADULT("young_adult", 1.95F, 2.2F, 80, 10, 0.3, minutes(60), Ride.FLIES, 1.15F);

	/** How a stage carries a saddled rider, if it does. */
	public enum Ride { NONE, WALKS, FLIES }

	public final String id;
	public final float width;
	public final float height;
	public final double health;
	public final double damage;
	public final double speed;
	/** Ticks lived in this stage before the next. */
	public final int growTicks;
	public final Ride ride;
	/** The ender dragon's own voice, raised: the smaller the dragon, the higher it squeaks. */
	public final float pitch;

	Stage(String id, float width, float height, double health, double damage, double speed, int growTicks,
			Ride ride, float pitch) {
		this.id = id;
		this.width = width;
		this.height = height;
		this.health = health;
		this.damage = damage;
		this.speed = speed;
		this.growTicks = growTicks;
		this.ride = ride;
		this.pitch = pitch;
	}

	public boolean rideable() {
		return ride != Ride.NONE;
	}

	public boolean flies() {
		return ride == Ride.FLIES;
	}

	/** A baby has four hearts and no business in a fight. */
	public boolean fights() {
		return this != BABY;
	}

	/** The stage after this one, or null when what comes next is the ender dragon. */
	public @Nullable Stage next() {
		int next = ordinal() + 1;
		return next < values().length ? values()[next] : null;
	}

	private static int minutes(int minutes) {
		return minutes * 60 * 20;
	}
}
