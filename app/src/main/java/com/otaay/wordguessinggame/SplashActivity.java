package com.otaay.wordguessinggame;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 1500; // 2 seconds
    private static final int UPDATE_REQUEST_CODE = 123;

    private AppUpdateManager appUpdateManager;
    private ImageView logoImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        logoImage = findViewById(R.id.logoImage);

        startSmoothLogoAnimation();

        appUpdateManager = AppUpdateManagerFactory.create(this);
        checkForUpdate();
    }

    /**
     * 🔥 Ultra-smooth, premium splash logo animation
     */
    private void startSmoothLogoAnimation() {

        // Enable GPU acceleration
        logoImage.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        // Initial state
        logoImage.setScaleX(0.8f);
        logoImage.setScaleY(0.8f);
        logoImage.setAlpha(0f);
        logoImage.setRotation(0f);

        /* Phase 1: Fade + Zoom In */
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(logoImage, View.ALPHA, 0f, 1f);
        fadeIn.setDuration(600);
        fadeIn.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator zoomInX = ObjectAnimator.ofFloat(logoImage, View.SCALE_X, 0.8f, 1.12f);
        ObjectAnimator zoomInY = ObjectAnimator.ofFloat(logoImage, View.SCALE_Y, 0.8f, 1.12f);
        zoomInX.setDuration(850);
        zoomInY.setDuration(850);
        zoomInX.setInterpolator(new DecelerateInterpolator());
        zoomInY.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator rotateIn = ObjectAnimator.ofFloat(logoImage, View.ROTATION, -0.6f, 0.6f);
        rotateIn.setDuration(850);
        rotateIn.setInterpolator(new DecelerateInterpolator());

        /* Phase 2: Gentle recoil */
        ObjectAnimator zoomOutX = ObjectAnimator.ofFloat(logoImage, View.SCALE_X, 1.12f, 0.97f);
        ObjectAnimator zoomOutY = ObjectAnimator.ofFloat(logoImage, View.SCALE_Y, 1.12f, 0.97f);
        zoomOutX.setDuration(380);
        zoomOutY.setDuration(380);
        zoomOutX.setInterpolator(new DecelerateInterpolator());
        zoomOutY.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator rotateOut = ObjectAnimator.ofFloat(logoImage, View.ROTATION, 0.6f, -0.3f);
        rotateOut.setDuration(380);
        rotateOut.setInterpolator(new DecelerateInterpolator());

        /* Phase 3: Settle */
        ObjectAnimator settleX = ObjectAnimator.ofFloat(logoImage, View.SCALE_X, 0.97f, 1f);
        ObjectAnimator settleY = ObjectAnimator.ofFloat(logoImage, View.SCALE_Y, 0.97f, 1f);
        settleX.setDuration(320);
        settleY.setDuration(320);
        settleX.setInterpolator(new DecelerateInterpolator());
        settleY.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator rotateSettle = ObjectAnimator.ofFloat(logoImage, View.ROTATION, -0.3f, 0f);
        rotateSettle.setDuration(320);
        rotateSettle.setInterpolator(new DecelerateInterpolator());

        /* Animator timeline (CORRECT way) */
        AnimatorSet animatorSet = new AnimatorSet();

        AnimatorSet phase1 = new AnimatorSet();
        phase1.playTogether(fadeIn, zoomInX, zoomInY, rotateIn);

        AnimatorSet phase2 = new AnimatorSet();
        phase2.playTogether(zoomOutX, zoomOutY, rotateOut);

        AnimatorSet phase3 = new AnimatorSet();
        phase3.playTogether(settleX, settleY, rotateSettle);

        animatorSet.playSequentially(phase1, phase2, phase3);
        animatorSet.start();
    }



    /**
     * 🔄 Check Play Store update
     */
    private void checkForUpdate() {
        Task<AppUpdateInfo> appUpdateInfoTask = appUpdateManager.getAppUpdateInfo();

        appUpdateInfoTask.addOnSuccessListener(appUpdateInfo -> {
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {

                try {
                    appUpdateManager.startUpdateFlowForResult(
                            appUpdateInfo,
                            AppUpdateType.IMMEDIATE,
                            this,
                            UPDATE_REQUEST_CODE
                    );
                } catch (Exception e) {
                    e.printStackTrace();
                    goToHome();
                }

            } else {
                goToHomeWithDelay();
            }
        }).addOnFailureListener(e -> {
            e.printStackTrace();
            goToHomeWithDelay();
        });
    }

    private void goToHomeWithDelay() {
        logoImage.postDelayed(this::goToHome, SPLASH_DURATION);
    }

    private void goToHome() {
        startActivity(new Intent(SplashActivity.this, HomeActivity.class));
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == UPDATE_REQUEST_CODE && resultCode != RESULT_OK) {
            Toast.makeText(this, "Update canceled", Toast.LENGTH_SHORT).show();
            goToHome();
        }
    }
}
