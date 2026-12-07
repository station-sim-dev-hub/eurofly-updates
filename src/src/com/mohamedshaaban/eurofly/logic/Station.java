package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/** A work station at the airport. */
public interface Station {
    String name();
    /** The rule the player must apply, announced once when the station opens. */
    String rule();
    Task next(Random random);
    /** Called at the start of a shift so ordered stations begin from step one. */
    default void reset() { }
    /** Steps in an ordered scenario; 0 for random-case stations. */
    default int stepCount() { return 0; }
}
