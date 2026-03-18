package com.otaay.wordguessinggame;

import android.content.Context;
import android.media.MediaPlayer;

public class SoundManager {

    private static SoundManager instance;
    private MediaPlayer musicPlayer;
    private Context context;

    private SoundManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized SoundManager getInstance(Context context) {
        if (instance == null) {
            instance = new SoundManager(context);
        }
        return instance;
    }

    public void playMusic() {
        // TODO: Implement music playback
    }

    public void stopMusic() {
        // TODO: Implement music stop
    }

    public void playSound(String sound) {
        // TODO: Implement sound effect playback
    }
}
