package com.mohamedshaaban.eurofly.logic;

/** One decision the player has to make at a station. */
public final class Task {
    public final String prompt;
    public final String[] options;
    public final int correct;
    public final String okText;
    public final String badText;
    public final String okSound;
    public final String badSound;
    /** Optional per-option sound effect played when the player picks that option. */
    public final String[] optionSounds;

    public Task(String prompt, String[] options, int correct, String okText, String badText,
                String okSound, String badSound, String[] optionSounds) {
        this.prompt = prompt;
        this.options = options;
        this.correct = correct;
        this.okText = okText;
        this.badText = badText;
        this.okSound = okSound;
        this.badSound = badSound;
        this.optionSounds = optionSounds;
    }

    public Task(String prompt, String[] options, int correct, String okText, String badText,
                String okSound, String badSound) {
        this(prompt, options, correct, okText, badText, okSound, badSound, null);
    }
}
