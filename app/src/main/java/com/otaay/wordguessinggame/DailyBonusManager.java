package com.otaay.wordguessinggame;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

public class DailyBonusManager {

    private static final String PREFS_NAME = "DailyBonusPrefs";
    private static final String KEY_LAST_CLAIMED_DAY = "lastClaimedDay";
    private static final String KEY_LAST_CLAIMED_DATE = "lastClaimedDate";

    private SharedPreferences sharedPreferences;

    public DailyBonusManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getCurrentDay() {
        long lastClaimedDate = sharedPreferences.getLong(KEY_LAST_CLAIMED_DATE, 0);
        int lastClaimedDay = sharedPreferences.getInt(KEY_LAST_CLAIMED_DAY, 0);

        if (lastClaimedDate == 0) {
            return 1;
        }

        if (isSameDay(lastClaimedDate, System.currentTimeMillis())) {
            return lastClaimedDay;
        }

        if (isNextDay(lastClaimedDate, System.currentTimeMillis())) {
            return (lastClaimedDay % 7) + 1;
        } 

        return 1;
    }

    public boolean canClaimBonus() {
        long lastClaimedDate = sharedPreferences.getLong(KEY_LAST_CLAIMED_DATE, 0);
        return !isSameDay(lastClaimedDate, System.currentTimeMillis());
    }

    public void bonusClaimed() {
        int currentDay = getCurrentDay();
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putLong(KEY_LAST_CLAIMED_DATE, System.currentTimeMillis());
        editor.putInt(KEY_LAST_CLAIMED_DAY, currentDay);
        editor.apply();
    }
    
    public int getBonusCoins(int day) {
        switch (day) {
            case 1: return 3;
            case 3: return 5;
            case 5: return 7;
            case 6: return 10;
            default: return 0;
        }
    }

    public int getBonusHints(int day) {
        switch (day) {
            case 2: return 1;
            case 4: return 2;
            case 7: return 5;
            default: return 0;
        }
    }

    private boolean isSameDay(long time1, long time2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(time1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(time2);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isNextDay(long time1, long time2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(time1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(time2);
        cal1.add(Calendar.DAY_OF_YEAR, 1);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
}
