package com.justgoatthings.horn;

/**
 * Per-goat horn sharpness access implemented by the Goat mixin. Presence of each horn stays in the vanilla
 * {@code HasLeftHorn}/{@code HasRightHorn} synced flags; sharpness is stored separately so old saves keep working.
 */
public interface GoatHornAccess {
	void jgt$setLeftHorn(boolean present);

	void jgt$setRightHorn(boolean present);

	int jgt$getLeftHornSharpness();

	void jgt$setLeftHornSharpness(int sharpness);

	int jgt$getRightHornSharpness();

	void jgt$setRightHornSharpness(int sharpness);

	boolean jgt$isLeftHornInstalled();

	void jgt$setLeftHornInstalled(boolean installed);

	boolean jgt$isRightHornInstalled();

	void jgt$setRightHornInstalled(boolean installed);
}
