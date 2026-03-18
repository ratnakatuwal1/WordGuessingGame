package com.otaay.wordguessinggame;

public class LevelSectionManager {

    private static final int LEVELS_PER_SECTION = 15;
    private int currentSection = 0;
    private int maxLevels;

    public LevelSectionManager(int maxLevels) {
        this.maxLevels = maxLevels;
    }

    public int getCurrentSection() {
        return currentSection;
    }

    public void nextSection() {
        if ((currentSection + 1) * LEVELS_PER_SECTION < maxLevels) {
            currentSection++;
        }
    }

    public void prevSection() {
        if (currentSection > 0) {
            currentSection--;
        }
    }

    public int getStartLevel() {
        return currentSection * LEVELS_PER_SECTION;
    }

    public int getEndLevel() {
        return Math.min(getStartLevel() + LEVELS_PER_SECTION, maxLevels);
    }
    
    public String getSectionTitle(){
        return "Levels " + (getStartLevel() + 1) + " - " + getEndLevel();
    }
}
