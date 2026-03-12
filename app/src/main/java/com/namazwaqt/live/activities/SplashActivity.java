package com.namazwaqt.live.activities;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.namazwaqt.live.R;

/**
 * SplashActivity — Launch screen with animated mosque dome logo,
 * Bismillah text, and permission/auth state checking.
 */
public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2500;
    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    private ImageView ivMosqueLogo;
    private TextView tvBismillah;
    private TextView tvAppName;
    private TextView tvTagline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize views
        ivMosqueLogo = findViewById(R.id.iv_mosque_logo);
        tvBismillah = findViewById(R.id.tv_bismillah);
        tvAppName = findViewById(R.id.tv_app_name);
        tvTagline = findViewById(R.id.tv_tagline);

        // Start animations
        startAnimations();

        // Delay then check permissions and auth
        new Handler(Looper.getMainLooper()).postDelayed(this::checkPermissionsAndNavigate, SPLASH_DURATION);
    }

    /**
     * Starts the splash screen animations:
     * - Mosque logo scales up and fades in
     * - Bismillah fades in
     * - App name slides up and fades in
     */
    private void startAnimations() {
        // Initially hidden
        ivMosqueLogo.setAlpha(0f);
        ivMosqueLogo.setScaleX(0.5f);
        ivMosqueLogo.setScaleY(0.5f);
        tvBismillah.setAlpha(0f);
        tvAppName.setAlpha(0f);
        tvAppName.setTranslationY(50f);
        if (tvTagline != null) {
            tvTagline.setAlpha(0f);
            tvTagline.setTranslationY(30f);
        }

        // Logo animation — scale up and fade in
        ObjectAnimator logoFade = ObjectAnimator.ofFloat(ivMosqueLogo, "alpha", 0f, 1f);
        ObjectAnimator logoScaleX = ObjectAnimator.ofFloat(ivMosqueLogo, "scaleX", 0.5f, 1f);
        ObjectAnimator logoScaleY = ObjectAnimator.ofFloat(ivMosqueLogo, "scaleY", 0.5f, 1f);
        AnimatorSet logoSet = new AnimatorSet();
        logoSet.playTogether(logoFade, logoScaleX, logoScaleY);
        logoSet.setDuration(800);
        logoSet.setInterpolator(new AccelerateDecelerateInterpolator());
        logoSet.start();

        // Bismillah fade in (delayed)
        ObjectAnimator bismillahFade = ObjectAnimator.ofFloat(tvBismillah, "alpha", 0f, 1f);
        bismillahFade.setStartDelay(400);
        bismillahFade.setDuration(600);
        bismillahFade.start();

        // App name slide up and fade in (delayed)
        ObjectAnimator nameFade = ObjectAnimator.ofFloat(tvAppName, "alpha", 0f, 1f);
        ObjectAnimator nameSlide = ObjectAnimator.ofFloat(tvAppName, "translationY", 50f, 0f);
        AnimatorSet nameSet = new AnimatorSet();
        nameSet.playTogether(nameFade, nameSlide);
        nameSet.setStartDelay(800);
        nameSet.setDuration(600);
        nameSet.start();

        // Tagline fade in
        if (tvTagline != null) {
            ObjectAnimator tagFade = ObjectAnimator.ofFloat(tvTagline, "alpha", 0f, 1f);
            ObjectAnimator tagSlide = ObjectAnimator.ofFloat(tvTagline, "translationY", 30f, 0f);
            AnimatorSet tagSet = new AnimatorSet();
            tagSet.playTogether(tagFade, tagSlide);
            tagSet.setStartDelay(1200);
            tagSet.setDuration(600);
            tagSet.start();
        }
    }

    /**
     * Checks location permission and auth state, then navigates accordingly.
     */
    private void checkPermissionsAndNavigate() {
        // Check location permission
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // Request location permission
            ActivityCompat.requestPermissions(this,
                    new String[] {
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST);
        } else {
            navigateBasedOnAuthState();
        }
    }

    /**
     * Navigates to AuthActivity or MainActivity based on login state.
     */
    private void navigateBasedOnAuthState() {
        // DEV MODE: Skip authentication, go straight to main screen
        // TODO: Re-enable auth check for production
        Intent intent = new Intent(this, MainActivity.class);

        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            // Navigate regardless of permission result
            // The map screen will handle showing rationale if denied
            navigateBasedOnAuthState();
        }
    }
}
