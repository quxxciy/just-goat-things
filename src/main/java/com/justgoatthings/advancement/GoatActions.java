package com.justgoatthings.advancement;

/**
 * String action identifiers used by the single {@code justgoatthings:goat_action} advancement trigger.
 * Each advancement criterion compares this string, so adding a new achievement does not require a new trigger class.
 */
public final class GoatActions {
	public static final String SALT_HARVEST = "salt_harvest";
	public static final String TAME_GOAT = "tame_goat";
	public static final String CLIMB_FOLLOW_HANG = "climb_follow_hang";
	public static final String EQUIP_HORN_CAPS = "equip_horn_caps";
	public static final String MOUNT_SADDLED_GOAT = "mount_saddled_goat";
	public static final String GOAT_RAM_KILL = "goat_ram_kill";
	public static final String DIP_BOOTS = "dip_boots";

	private GoatActions() {
	}
}
