package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/** A work station at the airport. */
public interface Station {
    String name();
    /** The rule the player must apply, announced once when the station opens. */
    String rule();
    Task next(Random random);
}
