package com.seibel.distanthorizons.core.util.threading;

import com.seibel.distanthorizons.core.config.Config;

/**
 * Quasar Horizons adaptive threads (adaptive-threads-2): the thread preset the player picks is the
 * normal level; while Distant Horizons has terrain waiting to be generated (world gen queue,
 * pregen) it uses every CPU thread, then drops back 3 s after the work runs out.
 * Off with -Dquasarhorizons.adaptiveThreads=false (the preset is then used as-is, like stock DH).
 */
public final class QuasarThreads
{
	public static final boolean ADAPTIVE = !"false".equals(System.getProperty("quasarhorizons.adaptiveThreads"));
	private static final long HOLD_NS = 3_000_000_000L;
	private static volatile long busyUntil;
	
	private QuasarThreads() {}
	
	/** Every CPU thread: the size of DH's pools and the limit while generating. */
	public static int fullThreads() { return Math.max(1, Runtime.getRuntime().availableProcessors()); }
	
	/** The player's preset. */
	public static int configuredThreads() { return Math.max(1, Config.Common.MultiThreading.numberOfThreads.get()); }
	
	/** Called whenever terrain generation work is waiting or running. */
	public static void markGenerating() { busyUntil = System.nanoTime() + HOLD_NS; }
	
	public static boolean isGenerating() { return ADAPTIVE && System.nanoTime() < busyUntil; }
	
	/** How many DH worker threads may run right now. */
	public static int limit()
	{
		int configured = configuredThreads();
		if (!ADAPTIVE) return configured;
		return isGenerating() ? Math.max(configured, fullThreads()) : configured;
	}
	
	/** Thread pool size: big enough for the generating limit. */
	public static int poolSize() { return ADAPTIVE ? Math.max(configuredThreads(), fullThreads()) : configuredThreads(); }
}
