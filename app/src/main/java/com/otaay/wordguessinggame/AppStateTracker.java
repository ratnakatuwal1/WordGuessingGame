package com.otaay.wordguessinggame;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

public class AppStateTracker extends Application implements DefaultLifecycleObserver {

    private static boolean isForeground = false;
    private Activity currentActivity = null;

    public static boolean isAppInForeground() {
        return isForeground;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // Register activity lifecycle callbacks
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            int started = 0;

            @Override
            public void onActivityStarted(Activity activity) {
                currentActivity = activity;
                started++;
                if (started == 1) {
                    isForeground = true;

                    // Only start music if this is HomeActivity
                    if (activity instanceof HomeActivity) {
                        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
                        boolean musicEnabled = prefs.getBoolean(SettingsActivity.KEY_MUSIC, true);
                        if (musicEnabled) {
                            MusicService.resumeMusic(activity);
                        }
                    }
                }
            }

            @Override
            public void onActivityStopped(Activity activity) {
                started--;
                if (started == 0) {
                    isForeground = false;
                    MusicService.pauseMusic();
                }
                if (currentActivity == activity) {
                    currentActivity = null;
                }
            }

            // Unused callbacks
            @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
            @Override public void onActivityResumed(Activity activity) {}
            @Override public void onActivityPaused(Activity activity) {}
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
            @Override public void onActivityDestroyed(Activity activity) {}
        });

        // Register for process lifecycle events (foreground/background)
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    // Called when app comes to foreground
    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        // Get the stored music preference
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        boolean musicEnabled = prefs.getBoolean(SettingsActivity.KEY_MUSIC, true);

        if (musicEnabled) {
            MusicService.resumeMusic(this);
        }
    }

    // Called when app goes to background
    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        MusicService.pauseMusic();
    }
}
