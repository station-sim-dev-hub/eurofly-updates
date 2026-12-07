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
    /** Optional effect that belongs to the scene itself, played when the step opens. */
    public final String sceneSound;

    public Task(String prompt, String[] options, int correct, String okText, String badText,
                String okSound, String badSound, String[] optionSounds, String sceneSound) {
        this.prompt = prompt;
        this.options = options;
        this.correct = correct;
        this.okText = okText;
        this.badText = badText;
        this.okSound = okSound;
        this.badSound = badSound;
        this.optionSounds = optionSounds;
        this.sceneSound = sceneSound;
    }

    public Task(String prompt, String[] options, int correct, String okText, String badText,
                String okSound, String badSound, String[] optionSounds) {
        this(prompt, options, correct, okText, badText, okSound, badSound, optionSounds, null);
    }

    public Task(String prompt, String[] options, int correct, String okText, String badText,
                String okSound, String badSound) {
        this(prompt, options, correct, okText, badText, okSound, badSound, null, null);
    }
}
