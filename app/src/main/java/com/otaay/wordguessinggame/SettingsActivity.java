package com.otaay.wordguessinggame;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsActivity extends AppCompatActivity {

    private SharedPreferences sharedPreferences;
    public static final String KEY_MUSIC = "music_enabled";
    private AdView bannerAdView;
    private SwitchMaterial musicSwitch;
    private LinearLayout shareAppButton, rateAppButton, updateAppButton, howToPlayButton, privacyPolicyButton, aboutButton;
    private TextView appVersionText;
    private ImageView backButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MobileAds.initialize(this, initializationStatus -> {});

        bannerAdView = findViewById(R.id.bannerAdView);
        AdRequest adRequest = new AdRequest.Builder().build();
        bannerAdView.loadAd(adRequest);

        sharedPreferences = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);

        musicSwitch = findViewById(R.id.musicSwitch);
        shareAppButton = findViewById(R.id.shareAppButton);
        rateAppButton = findViewById(R.id.rateAppButton);
        updateAppButton = findViewById(R.id.updateAppButton);
        howToPlayButton = findViewById(R.id.howToPlayButton);
        privacyPolicyButton = findViewById(R.id.privacyPolicy);
        aboutButton = findViewById(R.id.aboutButton);
        appVersionText = findViewById(R.id.appVersionText);
        backButton = findViewById(R.id.backButton);

        if (musicSwitch == null || shareAppButton == null || rateAppButton == null || updateAppButton == null || howToPlayButton == null || privacyPolicyButton == null || aboutButton == null || appVersionText == null || backButton == null) {
            Log.e("SettingsActivity", "A view in the layout is null, check the layout file.");
            // You might want to finish the activity or show an error message
            finish();
            return;
        }

        loadSettings();
        setupListeners();
        setAppVersion();
    }

    private void loadSettings() {
        musicSwitch.setChecked(sharedPreferences.getBoolean(KEY_MUSIC, true));
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());

        musicSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveBoolean(KEY_MUSIC, isChecked);

            if (isChecked) {
                MusicService.resumeMusic(this);
            } else {
                MusicService.pauseMusic();
            }
        });

        shareAppButton.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Check out this cool Word Guessing Game!\\nhttps://play.google.com/store/apps/details?id=\" + getPackageName()");
            startActivity(Intent.createChooser(shareIntent, "Share via"));
        });

        rateAppButton.setOnClickListener(v -> {
            final String appPackageName = getPackageName();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + appPackageName)));
            } catch (android.content.ActivityNotFoundException anfe) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + appPackageName)));
            }
        });

        privacyPolicyButton.setOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, PrivacyPolicy.class);
            startActivity(intent);
        });

        updateAppButton.setOnClickListener(v -> {
            String packageName = getPackageName();
            Uri playStoreUri = Uri.parse("market://details?id=" + packageName);
            Uri webUri = Uri.parse("https://play.google.com/store/apps/details?id=" + packageName);

            Intent intent = new Intent(Intent.ACTION_VIEW, playStoreUri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY |
                    Intent.FLAG_ACTIVITY_NEW_DOCUMENT |
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK);

            try {
                startActivity(intent);
            } catch (android.content.ActivityNotFoundException e) {
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
            }
        });

        howToPlayButton.setOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, HowToPlayActivity.class);
            startActivity(intent);
        });

        aboutButton.setOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, AboutActivity.class);
            startActivity(intent);
        });
    }

    private void saveBoolean(String key, boolean value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    private void setAppVersion() {
        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            String version = pInfo.versionName;
            appVersionText.setText("App Version: " + version);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bannerAdView != null) {
            bannerAdView.resume();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bannerAdView != null) {
            bannerAdView.destroy();
        }
    }
}
