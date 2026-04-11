package com.namazwaqt.live.ui.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.namazwaqt.live.MainActivity
import com.namazwaqt.live.R
import com.namazwaqt.live.utils.Constants

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNext: MaterialButton
    private lateinit var layoutIndicators: LinearLayout

    private val titles = intArrayOf(
        R.string.onboarding_title_1,
        R.string.onboarding_title_2,
        R.string.onboarding_title_3
    )

    private val descriptions = intArrayOf(
        R.string.onboarding_desc_1,
        R.string.onboarding_desc_2,
        R.string.onboarding_desc_3
    )

    private val images = intArrayOf(
        R.drawable.ic_mosque,
        R.drawable.ic_qibla,
        R.drawable.ic_quran
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.onboarding_viewpager)
        btnNext = findViewById(R.id.btn_next)
        layoutIndicators = findViewById(R.id.indicator_layout)

        val adapter = OnboardingAdapter(titles, descriptions, images)
        viewPager.adapter = adapter

        setupIndicators()
        setCurrentIndicator(0)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                setCurrentIndicator(position)
                if (position == titles.size - 1) {
                    btnNext.setText(R.string.get_started)
                } else {
                    btnNext.setText(R.string.next)
                }
            }
        })

        btnNext.setOnClickListener {
            if (viewPager.currentItem + 1 < titles.size) {
                viewPager.currentItem = viewPager.currentItem + 1
            } else {
                finishOnboarding()
            }
        }

        findViewById<View>(R.id.btn_skip).setOnClickListener { finishOnboarding() }
    }

    private fun setupIndicators() {
        // Clear existing indicators from XML to use dynamic ones
        layoutIndicators.removeAllViews()
        val indicators = arrayOfNulls<ImageView>(titles.size)
        val layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(8, 0, 8, 0)
        }

        for (i in indicators.indices) {
            indicators[i] = ImageView(applicationContext).apply {
                setImageDrawable(ContextCompat.getDrawable(applicationContext, R.drawable.bg_gold_circle))
                this.layoutParams = layoutParams
                alpha = 0.3f
            }
            layoutIndicators.addView(indicators[i])
        }
    }

    private fun setCurrentIndicator(index: Int) {
        val childCount = layoutIndicators.childCount
        for (i in 0 until childCount) {
            val imageView = layoutIndicators.getChildAt(i) as ImageView
            if (i == index) {
                imageView.alpha = 1.0f
                imageView.setImageDrawable(ContextCompat.getDrawable(applicationContext, R.drawable.bg_gold_circle))
            } else {
                imageView.alpha = 0.3f
                imageView.setImageDrawable(ContextCompat.getDrawable(applicationContext, R.drawable.bg_gold_circle))
            }
        }
    }

    private fun finishOnboarding() {
        val prefs = getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(Constants.KEY_FIRST_LAUNCH, false).apply()

        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
