package com.justgoatthings.riding;

public interface GoatRidingAccess {
	GoatRidingData jgt$getRidingData();

	boolean jgt$isSaddled();

	void jgt$setSaddled(boolean saddled);

	int jgt$getRideChargeTicks();

	void jgt$setRideChargeTicks(int chargeTicks);

	int jgt$getRideChargeCooldownTicks();

	void jgt$setRideChargeCooldownTicks(int cooldownTicks);
}
