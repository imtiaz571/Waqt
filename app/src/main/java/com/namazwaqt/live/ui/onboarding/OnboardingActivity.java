package com.namazwaqt.live.ui.onboarding;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.namazwaqt.live.MainActivity;
import com.namazwaqt.live.R;

public class OnboardingActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "waqt_prefs";
    private static final String KEY_FIRST_LAUNCH = "first_launch";

    private ViewPager2 viewPager;
    private MaterialButton btnNext;
    private TextView btnSkip;
    private View[] indicators;

    private final int[] titles = {
            R.string.onboarding_title_1,
            R.string.onboarding_title_2,
            R.string.onboarding_title_3
    };

    private final int[] descriptions = {
            R.string.onboarding_desc_1,
            R.string.onboarding_desc_2,
            R.string.onboarding_desc_3
    };

    private final int[] images = {
            R.drawable.ic_crescent_logo,
            R.drawable.ic_mosque,
            R.drawable.ic_live
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        viewPager = findViewById(R.id.onboarding_viewpager);
        btnNext = findViewById(R.id.btn_next);
        btnSkip = findViewById(R.id.btn_skip);

        indicators = new View[]{
                findViewById(R.id.indicator_1),
                findViewById(R.id.indicator_2),
                findViewById(R.id.indicator_3)
        };

        OnboardingAdapter adapter = new OnboardingAdapter(titles, descriptions, images);
        viewPager.setAdapter(adapter);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicators(position);
                if (position == titles.length - 1) {
                    btnNext.setText(R.string.get_started);
                    btnSkip.setVisibility(View.INVISIBLE);
                } else {
                    btnNext.setText(R.string.next);
                    btnSkip.setVisibility(View.VISIBLE);
                }
            }
        });

        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < titles.length - 1) {
                viewPager.setCurrentItem(current + 1);
            } else {
                finishOnboarding();
            }
        });

        btnSkip.setOnClickListener(v -> finishOnboarding());
    }

    private void updateIndicators(int position) {
        for (int i = 0; i < indicators.length; i++) {
            indicators[i].setAlpha(i == position ? 1.0f : 0.3f);
            indicators[i].setScaleX(i == position ? 1.2f : 1.0f);
            indicators[i].setScaleY(i == position ? 1.2f : 1.0f);
        }
    }

    private void finishOnboarding() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply();

        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
