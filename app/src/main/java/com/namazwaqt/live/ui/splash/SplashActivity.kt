package com.namazwaqt.live.ui.splash

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.ScaleAnimation
import androidx.appcompat.app.AppCompatActivity
import com.namazwaqt.live.MainActivity
import com.namazwaqt.live.R
import com.namazwaqt.live.ui.onboarding.OnboardingActivity
import com.namazwaqt.live.utils.Constants

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        animateLogo()

        Handler(Looper.getMainLooper()).postDelayed({ navigateNext() }, SPLASH_DELAY)
    }

    private fun animateLogo() {
        // Scale + Fade animation for logo
        val scaleAnimation = ScaleAnimation(
            0.5f, 1.0f, 0.5f, 1.0f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 1000
        }

        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 1000
        }

        val animationSet = AnimationSet(true).apply {
            addAnimation(scaleAnimation)
            addAnimation(fadeIn)
        }

        findViewById<View>(R.id.splash_logo).startAnimation(animationSet)

        // Fade in text elements
        val textFade = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 800
            startOffset = 500
        }

        findViewById<View>(R.id.splash_title).startAnimation(textFade)
        findViewById<View>(R.id.splash_subtitle).startAnimation(textFade)

        val taglineFade = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 800
            startOffset = 800
        }
        findViewById<View>(R.id.splash_tagline).startAnimation(taglineFade)
    }

    private fun navigateNext() {
        val prefs = getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean(Constants.KEY_FIRST_LAUNCH, true)

        val intent = if (isFirstLaunch) {
            Intent(this, OnboardingActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }

        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    companion object {
        private const val SPLASH_DELAY = 2500L
    }
}
