package com.mobboost;

/** Counters for what the booster actually did. Main thread only. */
public class SpawnStats {
    public long ticks;
    public long attempts;
    public long supplementalSpawned;
    public long naturalSeen;
    public long duplicatesSpawned;
    public long suppressedByCap;
    public long failedLocation;

    public void reset() {
        ticks = 0;
        attempts = 0;
        supplementalSpawned = 0;
        naturalSeen = 0;
        duplicatesSpawned = 0;
        suppressedByCap = 0;
        failedLocation = 0;
    }
}
