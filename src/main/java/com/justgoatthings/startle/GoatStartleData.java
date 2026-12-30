package com.justgoatthings.startle;

import org.jspecify.annotations.Nullable;

/**
 * Transient startle state of one goat.
 *
 * <p>A startle is a short reaction (lie on the side, freeze, get up). It is deliberately not persisted: after a
 * reload the goat should just stand normally instead of waking up in the middle of a startle pose.</p>
 */
public final class GoatStartleData {
	private boolean startling;
	private long startleUntil;
	private @Nullable String startleSource;

	public boolean isStartling() {
		return this.startling;
	}

	public long getStartleUntil() {
		return this.startleUntil;
	}

	public @Nullable String getStartleSource() {
		return this.startleSource;
	}

	public void start(long until, String source) {
		this.startling = true;
		this.startleUntil = until;
		this.startleSource = source;
	}

	public void stop() {
		this.startling = false;
		this.startleUntil = 0L;
		this.startleSource = null;
	}
}
