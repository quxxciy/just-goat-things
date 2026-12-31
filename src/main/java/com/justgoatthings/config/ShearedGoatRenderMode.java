package com.justgoatthings.config;

/**
 * How a sheared adult goat is rendered on the client.
 *
 * <p>{@link #DEFAULT} hides the separate {@code "body_fur"} child part. {@link #LEGACY} keeps the old
 * approach (scale the {@code "body"} part and use the sheared textures) for resource packs such as
 * Fresh Animations that replace the model through EMF/ETF and may not provide {@code "body_fur"}.</p>
 */
public enum ShearedGoatRenderMode {
	DEFAULT("text.autoconfig.justgoatthings.option.shearedGoatRenderMode.DEFAULT"),
	LEGACY("text.autoconfig.justgoatthings.option.shearedGoatRenderMode.LEGACY");

	private final String translationKey;

	ShearedGoatRenderMode(String translationKey) {
		this.translationKey = translationKey;
	}

	@Override
	public String toString() {
		return this.translationKey;
	}
}
