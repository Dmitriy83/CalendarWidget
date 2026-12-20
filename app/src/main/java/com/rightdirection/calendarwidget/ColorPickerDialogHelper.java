package com.rightdirection.calendarwidget;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

/**
 * Простой встроенный диалог выбора цвета (ARGB) без внешних библиотек.
 */
final class ColorPickerDialogHelper {

    interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    private static final int[] PRESETS = new int[]{
            Color.TRANSPARENT,
            0x80000000,
            Color.BLACK,
            Color.WHITE,
            Color.YELLOW,
            0xFFE66551,
            0xFFADDAE9,
            0xFF4CAF50,
            0xFF2196F3,
            0xFFFF9800,
            0xFF9C27B0,
            0xFF455A64
    };

    private ColorPickerDialogHelper() {
    }

    static AlertDialog show(Context context, int initialColor, final OnColorSelectedListener listener) {
        final float dp = context.getResources().getDisplayMetrics().density;
        final int[] argb = new int[]{
                Color.alpha(initialColor),
                Color.red(initialColor),
                Color.green(initialColor),
                Color.blue(initialColor)
        };

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * dp);
        root.setPadding(pad, pad, pad, pad);

        // Предпросмотр выбранного цвета + HEX
        final TextView preview = new TextView(context);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (48 * dp));
        previewLp.bottomMargin = (int) (12 * dp);
        preview.setLayoutParams(previewLp);
        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(14);
        root.addView(preview);

        final SeekBar[] bars = new SeekBar[4];
        final TextView[] labels = new TextView[4];
        final String[] names = new String[]{"A", "R", "G", "B"};

        Runnable updatePreview = () -> {
            int color = Color.argb(argb[0], argb[1], argb[2], argb[3]);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(color);
            bg.setStroke((int) Math.max(1, dp), 0x44000000);
            bg.setCornerRadius(6 * dp);
            preview.setBackground(bg);
            double luminance = (0.299 * argb[1] + 0.587 * argb[2] + 0.114 * argb[3]);
            boolean darkText = argb[0] < 128 || luminance > 150;
            preview.setTextColor(darkText ? Color.BLACK : Color.WHITE);
            preview.setText(String.format(Locale.US, "#%08X", color));
        };

        // Быстрые пресеты цветов (2 ряда по 6)
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = (int) (8 * dp);
            row.setLayoutParams(rowLp);

            for (int col = 0; col < 6; col++) {
                final int presetColor = PRESETS[rowIdx * 6 + col];
                View swatch = new View(context);
                int sz = (int) (34 * dp);
                LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(sz, sz);
                int m = (int) (4 * dp);
                sLp.setMargins(m, 0, m, 0);
                swatch.setLayoutParams(sLp);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(presetColor);
                bg.setStroke((int) Math.max(1, dp), 0x66000000);
                bg.setCornerRadius(6 * dp);
                swatch.setBackground(bg);
                swatch.setOnClickListener(v -> {
                    argb[0] = Color.alpha(presetColor);
                    argb[1] = Color.red(presetColor);
                    argb[2] = Color.green(presetColor);
                    argb[3] = Color.blue(presetColor);
                    for (int k = 0; k < 4; k++) {
                        bars[k].setProgress(argb[k]);
                        labels[k].setText(String.format(Locale.US, "%s: %d", names[k], argb[k]));
                    }
                    updatePreview.run();
                });
                row.addView(swatch);
            }
            root.addView(row);
        }

        // Слайдеры A / R / G / B
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = (int) (6 * dp);
            row.setLayoutParams(rowLp);

            TextView lbl = new TextView(context);
            lbl.setLayoutParams(new LinearLayout.LayoutParams((int) (54 * dp), LinearLayout.LayoutParams.WRAP_CONTENT));
            lbl.setText(String.format(Locale.US, "%s: %d", names[idx], argb[idx]));
            labels[idx] = lbl;

            SeekBar sb = new SeekBar(context);
            sb.setMax(255);
            sb.setProgress(argb[idx]);
            sb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    argb[idx] = progress;
                    labels[idx].setText(String.format(Locale.US, "%s: %d", names[idx], progress));
                    updatePreview.run();
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
            bars[idx] = sb;

            row.addView(lbl);
            row.addView(sb);
            root.addView(row);
        }

        updatePreview.run();

        ScrollView scroll = new ScrollView(context);
        scroll.addView(root);

        return new AlertDialog.Builder(context)
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    if (listener != null) {
                        listener.onColorSelected(Color.argb(argb[0], argb[1], argb[2], argb[3]));
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
