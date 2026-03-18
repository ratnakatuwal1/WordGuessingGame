package com.otaay.wordguessinggame;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class HomeActivity extends AppCompatActivity {
    private static final int MAX_TOTAL_LIVES = 15;
    private static final int MAX_LIVES_NORMAL = 5;
    private AdView bannerAdView;
    private RewardedAd rewardedAd;
    private int selectedLevel = 0;
    private android.os.Handler countdownHandler = new android.os.Handler();
    private Runnable countdownRunnable;
    private static final long LIFE_REFILL_INTERVAL = 5 * 60 * 1000; // 5 minutes
    private SharedPreferences sharedPreferences;
    private TextView homeCoinsText, homeLivesText, levelSectionTitle;
    private ImageView settingsButton, dailyRewardButton, prevSectionButton, nextSectionButton;
    private DailyBonusManager dailyBonusManager;
    private LevelSectionManager levelSectionManager;
    private GridLayout levelGrid;
    private TextView lifeCountdownText;
    private int coins;
    private int lives;
    private int currentLevel;
    private int freeHints;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MobileAds.initialize(this, initializationStatus -> {});

        bannerAdView = findViewById(R.id.bannerAdView);
        AdRequest adRequest = new AdRequest.Builder().build();
        bannerAdView.loadAd(adRequest);

        lifeCountdownText = findViewById(R.id.lifeCountdownText);
        homeCoinsText = findViewById(R.id.homeCoinsText);
        homeLivesText = findViewById(R.id.homeLivesText);
        settingsButton = findViewById(R.id.settingsButton);
        dailyRewardButton = findViewById(R.id.dailyRewardButton);
        levelSectionTitle = findViewById(R.id.levelSectionTitle);
        levelGrid = findViewById(R.id.levelGrid);
        prevSectionButton = findViewById(R.id.prevSectionButton);
        nextSectionButton = findViewById(R.id.nextSectionButton);

        sharedPreferences = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        dailyBonusManager = new DailyBonusManager(this);
        levelSectionManager = new LevelSectionManager(100); // Assuming 50 levels

        loadProgress();
        updateUI();
        displayLevels(false);
        setupListeners();
        startLifeCountdown();
        loadRewardedAd();
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                    "life_channel",
                    "Life Refill",
                    android.app.NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifies when lives are fully refilled");
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void loadRewardedAd() {
        AdRequest adRequest = new AdRequest.Builder().build();

        RewardedAd.load(
                this,
                "ca-app-pub-3940256099942544/5224354917", // TEST ID (replace later)
                adRequest,
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        rewardedAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        rewardedAd = null;
                    }
                }
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bannerAdView != null) {
            bannerAdView.resume();
        }
        loadProgress();
        startLifeCountdown();
        updateUI();
        displayLevels(false);

        boolean musicEnabled = sharedPreferences.getBoolean(SettingsActivity.KEY_MUSIC, true);
        if (musicEnabled) {
            startService(new Intent(this, MusicService.class));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        countdownHandler.removeCallbacks(countdownRunnable);


    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bannerAdView != null) {
            bannerAdView.destroy();
        }
    }

    private void loadProgress() {
        coins = sharedPreferences.getInt(MainActivity.KEY_COINS, 0);
        lives = sharedPreferences.getInt(MainActivity.KEY_LIVES, 5);
        currentLevel = sharedPreferences.getInt(MainActivity.KEY_CURRENT_LEVEL, 0);
        freeHints = sharedPreferences.getInt(MainActivity.KEY_FREE_HINTS, 5);
    }

    private void updateUI() {
        homeCoinsText.setText(String.valueOf(coins));
        homeLivesText.setText(String.valueOf(lives));
    }

    private void setupListeners() {
        settingsButton.setOnClickListener(v -> {
            Intent settingsIntent = new Intent(HomeActivity.this, SettingsActivity.class);
            startActivity(settingsIntent);
        });

        dailyRewardButton.setOnClickListener(v -> {
            showDailyRewardPopup();
        });

        prevSectionButton.setOnClickListener(v -> {
            levelSectionManager.prevSection();
            displayLevels(true);
        });

        nextSectionButton.setOnClickListener(v -> {
            levelSectionManager.nextSection();
            displayLevels(true);
        });
    }

    private void displayLevels(boolean animate) {
        if (animate) {
            Animation slideOut = AnimationUtils.loadAnimation(this, R.anim.slide_out_left);
            levelGrid.startAnimation(slideOut);
        }

        levelGrid.removeAllViews();
        levelSectionTitle.setText(levelSectionManager.getSectionTitle());

        int startLevel = levelSectionManager.getStartLevel();
        int endLevel = levelSectionManager.getEndLevel();

        for (int i = startLevel; i < endLevel; i++) {
            CardView levelCard = (CardView) LayoutInflater.from(this).inflate(R.layout.item_level, levelGrid, false);
            TextView levelNumberText = levelCard.findViewById(R.id.levelNumberText);
            ImageView lockIcon = levelCard.findViewById(R.id.lockIcon);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = 0;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(6, 6, 6, 6);
            levelCard.setLayoutParams(params);

            levelNumberText.setText(String.valueOf(i + 1));

            if (i <= currentLevel) {
                levelCard.setCardBackgroundColor(Color.parseColor("#FFB300"));
                lockIcon.setVisibility(View.GONE);
                levelNumberText.setVisibility(View.VISIBLE);
                final int levelIndex = i;
                levelCard.setOnClickListener(v -> {
                    selectedLevel = levelIndex;
                    showRewardedAdThenStartGame();
                });
            } else {
                levelCard.setCardBackgroundColor(Color.LTGRAY);
                lockIcon.setVisibility(View.VISIBLE);
                levelNumberText.setAlpha(0.5f);
            }
            levelGrid.addView(levelCard);
        }

        if (animate) {
            Animation slideIn = AnimationUtils.loadAnimation(this, R.anim.slide_in_right);
            levelGrid.startAnimation(slideIn);
        }
    }

    private void showRewardedAdThenStartGame() {
        if (rewardedAd != null) {

            rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    rewardedAd = null;
                    loadRewardedAd(); // load next ad
                    startGame();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    rewardedAd = null;
                    startGame();
                }
            });

            rewardedAd.show(this, rewardItem -> {
                // Optional: reward logic (coins, hints, etc.)
            });

        } else {
            // If ad not ready, don't block gameplay
            startGame();
            loadRewardedAd();
        }
    }

    private void startGame() {
        Intent intent = new Intent(HomeActivity.this, MainActivity.class);
        intent.putExtra("startLevel", selectedLevel);
        startActivity(intent);
    }


    private void showDailyRewardPopup() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.popup_daily_reward);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        GridLayout rewardsGrid = dialog.findViewById(R.id.rewardsGrid);
        Button claimRewardButton = dialog.findViewById(R.id.claimRewardButton);

        int currentDay = dailyBonusManager.getCurrentDay();

        for (int i = 1; i <= 7; i++) {
            CardView rewardCard = (CardView) LayoutInflater.from(this).inflate(R.layout.item_reward_card, rewardsGrid, false);
            TextView dayText = rewardCard.findViewById(R.id.dayText);
            ImageView rewardIcon = rewardCard.findViewById(R.id.rewardIcon);
            TextView rewardAmount = rewardCard.findViewById(R.id.rewardAmount);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(6, 6, 6, 6);
            rewardCard.setLayoutParams(params);

            dayText.setText("Day " + i);
            int bonusCoins = dailyBonusManager.getBonusCoins(i);
            int bonusHints = dailyBonusManager.getBonusHints(i);

            if (bonusCoins > 0 && bonusHints > 0) {
                rewardIcon.setImageResource(R.drawable.ic_coin);
                rewardAmount.setText("+" + bonusCoins + " / +" + bonusHints);
            } else if (bonusCoins > 0) {
                rewardIcon.setImageResource(R.drawable.ic_coin);
                rewardAmount.setText("+" + bonusCoins);
            } else {
                rewardIcon.setImageResource(R.drawable.ic_hint);
                rewardAmount.setText("+" + bonusHints);
            }

            if (i < currentDay) {
                rewardCard.setAlpha(0.5f);
            } else if (i == currentDay) {
                if (!dailyBonusManager.canClaimBonus()) {
                    rewardCard.setAlpha(0.5f);
                }
            } else {
                rewardCard.setCardBackgroundColor(Color.LTGRAY);
            }

            rewardsGrid.addView(rewardCard);
        }

        if (dailyBonusManager.canClaimBonus()) {
            claimRewardButton.setEnabled(true);
        } else {
            claimRewardButton.setEnabled(false);
            claimRewardButton.setText("Claimed");
        }

        claimRewardButton.setOnClickListener(v -> {
            claimBonus(currentDay);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void startLifeCountdown() {
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                long currentTime = System.currentTimeMillis();
                int lives = sharedPreferences.getInt(MainActivity.KEY_LIVES, MAX_LIVES_NORMAL);
                long lastRefill = sharedPreferences.getLong("last_refill_time", currentTime);

                int missingLives = MAX_LIVES_NORMAL - lives;
                long elapsed = currentTime - lastRefill;

                // Add lives if time passed while app was closed
                int livesToAdd = (int)(elapsed / LIFE_REFILL_INTERVAL);
                if (livesToAdd > 0) {
                    lives = Math.min(lives + livesToAdd, MAX_LIVES_NORMAL);
                    lastRefill = currentTime - (elapsed % LIFE_REFILL_INTERVAL);
                }

                sharedPreferences.edit()
                        .putInt(MainActivity.KEY_LIVES, lives)
                        .putLong("last_refill_time", lastRefill)
                        .apply();

                updateUI(); // update life display

                if (lives < MAX_LIVES_NORMAL) {
                    long remainingTime = LIFE_REFILL_INTERVAL - (elapsed % LIFE_REFILL_INTERVAL);
                    long minutes = (remainingTime / 1000) / 60;
                    long seconds = (remainingTime / 1000) % 60;
                    lifeCountdownText.setText(String.format("%02d:%02d", minutes, seconds));
                    lifeCountdownText.setVisibility(View.VISIBLE);

                    // Schedule notification when all lives are full
                    scheduleLifeFullNotification((MAX_LIVES_NORMAL - lives) * LIFE_REFILL_INTERVAL - elapsed);

                } else {
                    lifeCountdownText.setVisibility(View.GONE);
                }

                countdownHandler.postDelayed(this, 1000);
            }
        };

        countdownHandler.post(countdownRunnable);
    }

    private void scheduleLifeFullNotification(long delayMillis) {
        if (delayMillis <= 0) return;

        android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LifeFullReceiver.class);
        android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                this, 0, intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.setExact(android.app.AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delayMillis, pendingIntent);
    }



    private void claimBonus(int day) {
        int bonusCoins = dailyBonusManager.getBonusCoins(day);
        int bonusHints = dailyBonusManager.getBonusHints(day);

        coins += bonusCoins;
        freeHints += bonusHints;
        lives = Math.min(lives,  MAX_TOTAL_LIVES); // max 15 lives

        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(MainActivity.KEY_COINS, coins);
        editor.putInt(MainActivity.KEY_FREE_HINTS, freeHints);
        editor.putInt(MainActivity.KEY_LIVES, lives);
        editor.apply();

        dailyBonusManager.bonusClaimed();

        Toast.makeText(this, "You claimed your daily bonus!", Toast.LENGTH_SHORT).show();
        updateUI();
    }


}
