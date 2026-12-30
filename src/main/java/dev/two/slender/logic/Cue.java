package dev.two.slender.logic;

/** Los ruidos entre susto y susto (1.17): dónde pega cada uno y a partir de cuánta tensión. Puro. */
public enum Cue {
    STEPS(true, true, 0), BREATH(true, true, 0.25), WHISPER(true, true, 0), FLICKER(true, true, 0), SCREAM(true, true, 0.25),
    KNOCKS(true, false, 0), DOOR(true, false, 0), CREAK(true, false, 0), LAUGH(true, false, 0.4), FAKE_PAGE(true, true, 0.25),
    BRANCH(false, true, 0), WINGS(false, true, 0), HOWL(false, true, 0.4);

    private final boolean indoors;
    private final boolean outdoors;
    private final double tension;

    Cue(boolean indoors, boolean outdoors, double tension) {
        this.indoors = indoors;
        this.outdoors = outdoors;
        this.tension = tension;
    }

    public boolean fits(boolean indoors, double tension, boolean escape) {
        if (escape) {
            return this == STEPS || this == BREATH || this == WHISPER;
        }
        return (indoors ? this.indoors : this.outdoors) && tension >= this.tension;
    }
}
