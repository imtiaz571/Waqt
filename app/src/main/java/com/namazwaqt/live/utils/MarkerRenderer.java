package com.namazwaqt.live.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.namazwaqt.live.R;
import com.namazwaqt.live.models.Mosque;

/**
 * MarkerRenderer — Creates custom map marker bitmaps for mosques.
 * 
 * Features:
 * - Green mosque dome icon
 * - Mosque name below (truncated to 20 chars)
 * - Next prayer name + time in a rounded bubble above
 * - Pulsing green ring when mosque is live broadcasting
 */
public class MarkerRenderer {

    private static final String TAG = "MarkerRenderer";
    private static final int MAX_NAME_LENGTH = 20;

    private final Context context;

    // ==================== Constructor ====================

    public MarkerRenderer(Context context) {
        this.context = context;
    }

    // ==================== Custom Marker Creation ====================

    /**
     * Creates a custom marker bitmap for a mosque.
     * Returns a Bitmap that can be used as a TomTom marker icon.
     * 
     * @param mosque         The mosque data
     * @param nextPrayerName Next prayer name (e.g., "Asr")
     * @param nextPrayerTime Next prayer time (e.g., "3:45 PM")
     * @return Bitmap for use with TomTom MarkerOptions
     */
    public Bitmap createMarkerBitmap(Mosque mosque, String nextPrayerName, String nextPrayerTime) {
        return createMarkerBitmapInternal(
                mosque.getName(),
                nextPrayerName,
                nextPrayerTime,
                mosque.isLiveBroadcasting());
    }

    /**
     * Creates a custom marker bitmap programmatically.
     * 
     * @param mosqueName The mosque name
     * @param prayerName The next prayer name
     * @param prayerTime The next prayer time
     * @param isLive     Whether the mosque is live broadcasting
     * @return Bitmap suitable for a map marker
     */
    private Bitmap createMarkerBitmapInternal(String mosqueName, String prayerName, String prayerTime, boolean isLive) {
        // Dimensions for the marker
        int width = 280;
        int height = 160;
        int bubbleHeight = 45;
        int iconSize = 50;
        int padding = 12;

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // ---- Prayer Time Bubble (top) ----
        Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bubblePaint.setColor(Color.parseColor("#1B5E20")); // Primary green
        bubblePaint.setStyle(Paint.Style.FILL);

        String bubbleText = (prayerName != null ? prayerName : "") + " • " + (prayerTime != null ? prayerTime : "");
        float bubbleWidth = measureTextWidth(bubbleText, 22) + (padding * 4);
        float bubbleLeft = (width - bubbleWidth) / 2f;

        // Draw rounded bubble
        canvas.drawRoundRect(bubbleLeft, 0, bubbleLeft + bubbleWidth, bubbleHeight, 16, 16, bubblePaint);

        // Draw bubble triangle pointer
        Paint trianglePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trianglePaint.setColor(Color.parseColor("#1B5E20"));
        trianglePaint.setStyle(Paint.Style.FILL);
        float cx = width / 2f;
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(cx - 8, bubbleHeight);
        path.lineTo(cx, bubbleHeight + 10);
        path.lineTo(cx + 8, bubbleHeight);
        path.close();
        canvas.drawPath(path, trianglePaint);

        // Draw bubble text
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(22);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        canvas.drawText(bubbleText, width / 2f, bubbleHeight - 14, textPaint);

        // ---- Live Broadcasting Ring ----
        if (isLive) {
            Paint livePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            livePaint.setColor(Color.parseColor("#4CAF50"));
            livePaint.setStyle(Paint.Style.STROKE);
            livePaint.setStrokeWidth(4);
            float centerX = width / 2f;
            float centerY = bubbleHeight + 10 + iconSize / 2f + 8;
            canvas.drawCircle(centerX, centerY, iconSize / 2f + 10, livePaint);
        }

        // ---- Mosque Icon (center) ----
        Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        iconPaint.setColor(Color.parseColor("#1B5E20"));
        iconPaint.setStyle(Paint.Style.FILL);

        // Draw a simple dome shape for the mosque icon
        float iconCenterX = width / 2f;
        float iconTop = bubbleHeight + 15;

        // Dome arc
        canvas.drawArc(
                iconCenterX - iconSize / 2f, iconTop,
                iconCenterX + iconSize / 2f, iconTop + iconSize,
                180, 180, true, iconPaint);

        // Base rectangle
        canvas.drawRect(
                iconCenterX - iconSize / 2f, iconTop + iconSize / 2f,
                iconCenterX + iconSize / 2f, iconTop + iconSize / 2f + 15,
                iconPaint);

        // ---- Mosque Name (bottom) ----
        Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        namePaint.setColor(Color.parseColor("#212121"));
        namePaint.setTextSize(20);
        namePaint.setTextAlign(Paint.Align.CENTER);
        namePaint.setTypeface(Typeface.DEFAULT_BOLD);

        String truncatedName = truncateName(mosqueName);
        canvas.drawText(truncatedName, width / 2f, height - 5, namePaint);

        return bitmap;
    }

    /**
     * Creates a simple default mosque marker bitmap (green pin with mosque icon).
     * Used as a fallback when custom rendering is too expensive.
     * 
     * @return Bitmap for a simple mosque marker
     */
    public Bitmap createSimpleMarkerBitmap() {
        int size = 80;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#1B5E20"));
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 4, paint);

        // White border
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 4, borderPaint);

        // Dome symbol
        Paint domePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        domePaint.setColor(Color.WHITE);
        domePaint.setStyle(Paint.Style.FILL);
        canvas.drawArc(size / 2f - 16, size / 2f - 16,
                size / 2f + 16, size / 2f + 16,
                180, 180, true, domePaint);

        return bitmap;
    }

    // ==================== Helper Methods ====================

    /**
     * Truncates a name to MAX_NAME_LENGTH characters with "..." suffix.
     */
    private String truncateName(String name) {
        if (name == null)
            return "";
        if (name.length() <= MAX_NAME_LENGTH)
            return name;
        return name.substring(0, MAX_NAME_LENGTH - 3) + "...";
    }

    /**
     * Measures the rendered width of text in pixels.
     */
    private float measureTextWidth(String text, float textSize) {
        Paint paint = new Paint();
        paint.setTextSize(textSize);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        return paint.measureText(text);
    }

    /**
     * Converts dp to pixels.
     */
    private int dpToPx(int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
