package com.otaay.wordguessinggame;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Vibrator;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
//    private static final int MAX_AUTO_LIVES = 5;
    private static final int MAX_TOTAL_LIVES = 15;
//    private long lastLifeFillTime;
   // private static final long LIFE_FILL_INTERVAL = 5 * 60 * 1000;
    // UI Elements
    private AdView bannerAdView;
    private static final int AD_EVERY_N_LEVEL = 4;
    private boolean rewardForLevelStart = false;
    private RewardedAd rewardedAd;
    private TextView resultText;
    private boolean rewardForHint = false;
    private boolean rewardForLife = false;
    private CardView hintCardView;
    private TextView hintDisplayText;
    private TextView levelIndicator, sentenceText, livesText, coinsText, freeHintsText;
    private EditText answerInput;
    private Button submitButton, hintButton, buyLifeButton;
    private CardView cardView;
    private ImageView backButton, settingsButton;

    // Game State
    private List<GameLevel> allLevels;
    private int currentLevelIndex;
    private int lives;
    private int coins;
    private int freeHints;
    private GameLevel currentLevel;

    // SharedPreferences for persistence
    private SharedPreferences sharedPreferences;
    public static final String PREFS_NAME = "WordGuessingGamePrefs";
    public static final String KEY_CURRENT_LEVEL = "currentLevel";
    public static final String KEY_LIVES = "lives";
    public static final String KEY_COINS = "coins";
    public static final String KEY_FREE_HINTS = "freeHints";
    public static final String KEY_VIBRATION = "vibration";

    private SoundManager soundManager;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        resultText = findViewById(R.id.resultText);

        MobileAds.initialize(this, initializationStatus -> {});

        bannerAdView = findViewById(R.id.bannerAdView);
        AdRequest adRequest = new AdRequest.Builder().build();
        bannerAdView.loadAd(adRequest);

        initializeViews();
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        soundManager = SoundManager.getInstance(this);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        loadRewardedAd();
        loadProgress();

        allLevels = new ArrayList<>();
        loadLevelsFromAssets();

        if (allLevels.size() > 0) {
            int startLevel = getIntent().getIntExtra("startLevel", -1);
            // Only override saved progress if starting level is ahead
            if (startLevel != -1 && startLevel > currentLevelIndex) {
                currentLevelIndex = startLevel;
            }
            loadLevel(currentLevelIndex);
        } else {
            Toast.makeText(this, "Error: Could not load levels.", Toast.LENGTH_LONG).show();
        }

        setupListeners();
    }

    private void loadRewardedAd() {
        AdRequest adRequest = new AdRequest.Builder().build();

        RewardedAd.load(this, "ca-app-pub-3940256099942544/5224354917", adRequest, new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd ad) {
                rewardedAd = ad;
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                rewardedAd = null;
            }
        });
    }

    private void initializeViews() {
        levelIndicator = findViewById(R.id.levelIndicator);
        sentenceText = findViewById(R.id.sentenceText);
        livesText = findViewById(R.id.livesText);
        coinsText = findViewById(R.id.coinsText);
        answerInput = findViewById(R.id.answerInput);
        submitButton = findViewById(R.id.submitButton);
        hintButton = findViewById(R.id.hintButton);
        buyLifeButton = findViewById(R.id.buyLifeButton);
        cardView = findViewById(R.id.cardView);
        freeHintsText = findViewById(R.id.freeHintsText);
        backButton = findViewById(R.id.backButton);
        settingsButton = findViewById(R.id.settingsButton);
        answerInput.requestFocus();
        hintCardView = findViewById(R.id.hintCardView);
        hintDisplayText = findViewById(R.id.hintDisplayText);

        hintCardView.setVisibility(View.GONE);

    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        settingsButton.setOnClickListener(v -> {
            Intent settingsIntent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(settingsIntent);
        });

        submitButton.setOnClickListener(v -> handleSubmit());
        hintButton.setOnClickListener(v -> useHint());
        buyLifeButton.setOnClickListener(v -> buyLife());

        answerInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                submitButton.setEnabled(s.toString().trim().length() > 0);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bannerAdView != null) {
            bannerAdView.destroy();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopService(new Intent(this, MusicService.class));
    }


    private void loadLevelsFromAssets() {
        try {
            InputStream is = getAssets().open("levels.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String json = new String(buffer, StandardCharsets.UTF_8);

            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                GameLevel level = new GameLevel();
                level.setSentence(jsonObject.getString("sentence"));
                level.setAnswer(jsonObject.getString("answer"));
                level.setHint(jsonObject.getString("hint"));
                allLevels.add(level);
            }
        } catch (IOException | JSONException e) {
            e.printStackTrace();
        }
    }

    private void loadLevel(int levelIndex) {
        if (levelIndex >= allLevels.size()) {
            showGameFinished();
            return;
        }
        int levelNumber = levelIndex + 1;
        if (levelNumber % AD_EVERY_N_LEVEL == 0) {
            rewardForLevelStart = true;
            showLevelStartAd(levelIndex);
            return; // ⛔ wait until ad finishes
        }
        loadLevelNormally(levelIndex);
        currentLevel = allLevels.get(levelIndex);
        currentLevelIndex = levelIndex;

        levelIndicator.setText("LEVEL " + (currentLevelIndex + 1));
        sentenceText.setText(currentLevel.getSentence());
        answerInput.setText("");

        // Reset hint box for new level
        hintDisplayText.setText("Hint will appear here");
        hintCardView.setVisibility(View.VISIBLE);

        updateStatsUI();
        saveProgress();
    }

    private void showLevelStartAd(int levelIndex) {
        if (rewardedAd != null) {

            rewardedAd.show(this, rewardItem -> {
                // No reward needed, just continue
            });

            rewardedAd.setFullScreenContentCallback(
                    new com.google.android.gms.ads.FullScreenContentCallback() {

                        @Override
                        public void onAdDismissedFullScreenContent() {
                            rewardedAd = null;
                            loadRewardedAd(); // preload next
                            rewardForLevelStart = false;
                            loadLevelNormally(levelIndex);
                        }

                        @Override
                        public void onAdFailedToShowFullScreenContent(
                                @NonNull com.google.android.gms.ads.AdError adError) {
                            rewardedAd = null;
                            rewardForLevelStart = false;
                            loadLevelNormally(levelIndex);
                        }
                    });

        } else {
            // Ad not ready → don’t block game
            loadRewardedAd();
            rewardForLevelStart = false;
            loadLevelNormally(levelIndex);
        }
    }

    private void loadLevelNormally(int levelIndex) {
        currentLevel = allLevels.get(levelIndex);
        currentLevelIndex = levelIndex;

        levelIndicator.setText("LEVEL " + (currentLevelIndex + 1));
        sentenceText.setText(currentLevel.getSentence());
        answerInput.setText("");

        resultText.setVisibility(View.GONE);
        resultText.setText("");

        hintDisplayText.setText("Hint will appear here");
        hintCardView.setVisibility(View.VISIBLE);

        submitButton.setEnabled(true);
        answerInput.setEnabled(true);

        updateStatsUI();
        saveProgress();
    }


    private void handleSubmit() {
        String userAnswer = answerInput.getText().toString().trim().toUpperCase();
        String correctAnswer = currentLevel.getAnswer().toUpperCase();

        if (userAnswer.equals(correctAnswer)) {
            handleCorrectAnswer();
        } else {
            handleWrongAnswer();
        }
        saveProgress();
    }
    
    private void handleCorrectAnswer(){
        coins++;

        resultText.setText("✅ Correct Answer!");
        resultText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        resultText.setVisibility(View.VISIBLE);

        Animation fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
        resultText.startAnimation(fadeIn);

        Animation winAnimation = AnimationUtils.loadAnimation(this, R.anim.win_animation);
        cardView.startAnimation(winAnimation);

        currentLevelIndex++;

        // Delay next level so player can see result
        resultText.postDelayed(() -> {
            resultText.setVisibility(View.GONE); // hide after delay
            loadLevel(currentLevelIndex);
        }, 2000);
    }
    
    private void handleWrongAnswer(){
        if (lives <= 0) {
            gameOver();
            return;
        }

        lives = Math.max(0, lives - 1);
        answerInput.setText("");

        resultText.setText("❌ Wrong Answer!");
        resultText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        resultText.setVisibility(View.VISIBLE);

        Animation shake = AnimationUtils.loadAnimation(this, R.anim.lose_animation);
        resultText.startAnimation(shake);
        cardView.startAnimation(shake);

        // Vibration
        if (sharedPreferences.getBoolean(KEY_VIBRATION, true)) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(
                        android.os.VibrationEffect.createOneShot(
                                400,
                                android.os.VibrationEffect.DEFAULT_AMPLITUDE
                        )
                );
            } else {
                vibrator.vibrate(400);
            }
        }

        updateStatsUI();

        if (lives == 0) {
            submitButton.setEnabled(false);
            answerInput.setEnabled(false);
            gameOver();
        }
    }

    private void useHint() {
        if (freeHints > 0) {
            freeHints--;
            showHint();
        }
        else if (coins >= 3) {
            coins -= 3;
            showHint();
        }
        else {
            showRewardDialog("hint");
        }

        updateStatsUI();
        saveProgress();
    }

    private void showHint() {
        hintDisplayText.setText("Hint: " + currentLevel.getHint());
        hintCardView.setVisibility(View.VISIBLE);
    }

    private void buyLife() {
        if (coins >= 5) {
            coins -= 5;
            lives = Math.min(lives + 1, MAX_TOTAL_LIVES);
            Toast.makeText(this, "You bought a life!", Toast.LENGTH_SHORT).show();
        } else {
            showRewardDialog("life");
        }

        updateStatsUI();
        saveProgress();
    }

    private void showRewardDialog(String type) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("No Resources");
        builder.setMessage("Watch an ad to get 1 " + type + "?");

        builder.setPositiveButton("Watch Ad", (dialog, which) -> {
            if (type.equals("hint")) {
                rewardForHint = true;
            } else {
                rewardForLife = true;
            }
            showRewardedAd();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showRewardedAd() {
        if (rewardedAd != null) {
            rewardedAd.show(this, rewardItem -> {
                if (rewardForHint) {
                    freeHints++;
                    Toast.makeText(this, "You earned 1 free hint!", Toast.LENGTH_SHORT).show();
                    rewardForHint = false;
                }

                if (rewardForLife) {
                    lives = Math.min(lives + 1, MAX_TOTAL_LIVES);
                    Toast.makeText(this, "You earned 1 life!", Toast.LENGTH_SHORT).show();
                    rewardForLife = false;
                }

                updateStatsUI();
                saveProgress();
                loadRewardedAd(); // load next ad
            });
        } else {
            Toast.makeText(this, "Ad not ready, try again later.", Toast.LENGTH_SHORT).show();
            loadRewardedAd();
        }
    }


    private void gameOver() {
        // soundManager.playSound("gameover");
        // if (sharedPreferences.getBoolean(SettingsActivity.KEY_VIBRATION, true)) {
        //     vibrator.vibrate(1000);
        // }
        Animation gameOverAnimation = AnimationUtils.loadAnimation(this, R.anim.game_over_animation);
        cardView.startAnimation(gameOverAnimation);
        showGameOverDialog();
    }

    private void showGameOverDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_game_over, null);

        Button buyLifeBtn = dialogView.findViewById(R.id.buyLifeButtonDialog);
        Button watchAdBtn = dialogView.findViewById(R.id.watchAdButtonDialog);
        Button endGameBtn = dialogView.findViewById(R.id.endGameButtonDialog);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        buyLifeBtn.setOnClickListener(v -> {
            if (coins >= 5) {
                coins -= 5;
                lives = Math.min(lives + 1, MAX_TOTAL_LIVES);
                updateStatsUI();
                saveProgress();
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Not enough coins!", Toast.LENGTH_SHORT).show();
                showRewardDialog("life");
            }
        });

        watchAdBtn.setOnClickListener(v -> {
            rewardForLife = true;
            showRewardedAd();
            dialog.dismiss();
        });

        endGameBtn.setOnClickListener(v -> {
            dialog.dismiss();
            endGame();
        });

        dialog.show();
    }

    private void showGameFinished() {
        Toast.makeText(this, "Congratulations! You have completed all levels!", Toast.LENGTH_LONG).show();
        endGame();
    }

    private void endGame() {
        Intent intent = new Intent(MainActivity.this, FinalScoreActivity.class);
        intent.putExtra("points", coins);
        startActivity(intent);
        finish();
    }

    private void updateStatsUI() {
        livesText.setText(String.valueOf(lives));
        coinsText.setText(String.valueOf(coins));
        freeHintsText.setText("Free Hints: " + freeHints);
    }

    private void saveProgress() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(MainActivity.KEY_CURRENT_LEVEL, currentLevelIndex);
        editor.putInt(MainActivity.KEY_LIVES, lives);
        editor.putInt(MainActivity.KEY_COINS, coins);
        editor.putInt(MainActivity.KEY_FREE_HINTS, freeHints);
        //editor.putLong("lastLifeFillTime", lastLifeFillTime); // save life fill timestamp
        editor.apply();
    }

    private void loadProgress() {
        coins = sharedPreferences.getInt(MainActivity.KEY_COINS, 0);
        lives = sharedPreferences.getInt(MainActivity.KEY_LIVES, 5);
        currentLevelIndex = sharedPreferences.getInt(KEY_CURRENT_LEVEL, 0);
        freeHints = sharedPreferences.getInt(KEY_FREE_HINTS, 5);
       // lastLifeFillTime = sharedPreferences.getLong("lastLifeFillTime", System.currentTimeMillis());

       // refillLivesIfNeeded();
    }

//    private void refillLivesIfNeeded() {
//        long now = System.currentTimeMillis();
//        long elapsed = now - lastLifeFillTime;
//
//        int livesToAdd = (int) (elapsed / LIFE_FILL_INTERVAL); // how many lives to refill
//        if (livesToAdd > 0) {
//            lives = Math.min(lives + livesToAdd, MAX_AUTO_LIVES); // only auto-fill up to MAX_AUTO_LIVES
//            lastLifeFillTime += livesToAdd * LIFE_FILL_INTERVAL; // move forward last fill time
//            saveProgress();
//        }
//    }


    @Override
    protected void onResume() {
        super.onResume();

        if (bannerAdView != null) {
            bannerAdView.resume();
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean musicEnabled = prefs.getBoolean(SettingsActivity.KEY_MUSIC, true);

        if (musicEnabled) {
            startService(new Intent(this, MusicService.class));
        }
    }
}
