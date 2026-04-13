package com.example.music.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ColorDrawable;
import android.view.View;

import androidx.core.graphics.ColorUtils;

public class BackgroudUtil {

    // 🔧 ZENTRAL ÄNDERBAR
    private static final int OVERLAY_COLOR = Color.parseColor("#1A1A1A"); // 0D0D0D = 5 % || 1A1A1A = 10% || 262626 = 15%
    private static final float OVERLAY_ALPHA = 0.95f;
    private static final int FALLBACK_COLOR = Color.parseColor("#1A1A1A");

    public static void applyFromBitmap(View target, Bitmap artwork) {
        if (target == null) return;

        if (artwork == null) {
            applyDefault(target);
            return;
        }

        Bitmap scaled = Bitmap.createScaledBitmap(artwork, 40, 40, true);
        int baseColor = calculateAverageColorIgnoringGray(scaled);

        Drawable baseLayer = new ColorDrawable(baseColor);
        Drawable overlayLayer = new ColorDrawable(
                ColorUtils.setAlphaComponent(
                        OVERLAY_COLOR,
                        (int) (255 * OVERLAY_ALPHA)
                )
        );

        LayerDrawable layers = new LayerDrawable(
                new Drawable[]{baseLayer, overlayLayer}
        );

        target.setBackground(layers);
    }

    public static void applyDefault(View target) {
        if (target == null) return;
        target.setBackgroundColor(FALLBACK_COLOR);
    }

    private static int calculateAverageColorIgnoringGray(Bitmap bitmap) {
        if (bitmap == null) return FALLBACK_COLOR;

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        long sumR = 0, sumG = 0, sumB = 0;
        int count = 0;

        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        float[] hsl = new float[3];

        for (int color : pixels) {
            int r = (color >> 16) & 0xFF;
            int g = (color >> 8) & 0xFF;
            int b = color & 0xFF;

            RGBToHSL(r, g, b, hsl);

            float saturation = hsl[1];
            float lightness  = hsl[2];

            // Grau / zu hell / zu dunkel ignorieren
            if (lightness < 0.15f) continue;
            if (lightness > 0.85f) continue;
            if (saturation < 0.15f) continue;

            sumR += r;
            sumG += g;
            sumB += b;
            count++;
        }

        if (count == 0) return FALLBACK_COLOR;

        return Color.rgb(
                (int) (sumR / count),
                (int) (sumG / count),
                (int) (sumB / count)
        );
    }
    private static void RGBToHSL(int r, int g, int b, float[] hsl) {
        float rf = r / 255f;
        float gf = g / 255f;
        float bf = b / 255f;

        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float delta = max - min;

        // Lightness
        float l = (max + min) / 2f;

        float h, s;

        if (delta == 0f) {
            h = 0f;
            s = 0f;
        } else {
            // Saturation
            s = delta / (1f - Math.abs(2f * l - 1f));

            // Hue
            if (max == rf) {
                h = ((gf - bf) / delta) % 6f;
            } else if (max == gf) {
                h = ((bf - rf) / delta) + 2f;
            } else {
                h = ((rf - gf) / delta) + 4f;
            }

            h *= 60f;
            if (h < 0f) h += 360f;
        }

        hsl[0] = h; // 0–360
        hsl[1] = s; // 0–1
        hsl[2] = l; // 0–1
    }

}
