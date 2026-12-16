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
	
	/**
	 * The limit while generating (adaptive-threads-3): every CPU thread except a reserve for the render
	 * thread, the integrated server and Minecraft's section builders. All 24 threads starved the render
	 * thread while walking into new terrain (every render-thread timer ~2-3x slower, 0.1% lows 23 FPS).
	 * Reserve = a quarter of the threads, at least 4 (24 -> 18). -Dquasarhorizons.genThreads=N overrides.
	 */
	public static int fullThreads()
	{
		int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
		Integer forced = Integer.getInteger("quasarhorizons.genThreads");
		if (forced != null && forced > 0) return Math.min(forced, cores);
		return Math.max(1, cores - Math.max(4, cores / 4));
	}
	
	/** The player's preset. */
	public static int configuredThreads() { return Math.max(1, Config.Common.MultiThreading.numberOfThreads.get()); }
	
	private static volatile long pregenUntil;
	/** gen-anchor-1: DH's pregen is running (its area may lie outside the generation anchor). */
	public static void markPregen() { pregenUntil = System.nanoTime() + HOLD_NS; markGenerating(); }
	public static boolean isPregen() { return System.nanoTime() < pregenUntil; }
	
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
	public static int poolSize() { return ADAPTIVE ? Math.max(configuredThreads(), Math.max(1, Runtime.getRuntime().availableProcessors())) : configuredThreads(); }
}
