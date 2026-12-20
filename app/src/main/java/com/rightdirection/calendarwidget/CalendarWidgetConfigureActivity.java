package com.rightdirection.calendarwidget;

import android.Manifest;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.HashMap;
import java.util.Map;

/**
 * Экран настроек для виджета {@link CalendarWidgetProvider CalendarWidgetProvider}.
 */
public class CalendarWidgetConfigureActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "com.rightdirection.calendarwidget.CalendarWidgetProvider";
    private static final String PREF_PREFIX_KEY = "appwidget_";
    private static final String STATE_PENDING_COLORS = "state_pending_colors";

    public static final String PREF_KEY_TEXT_COLOR = "text_color";
    public static final String PREF_KEY_BACKGROUND_COLOR = "background_color";
    public static final String PREF_KEY_EVENT_TEXT_SIZE = "text_size";
    public static final String PREF_KEY_TODAY_TEXT_COLOR = "today_text_color";
    public static final String PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED = "number_of_events_displayed";
    public static final String PREF_KEY_IS_SHOW_CALENDAR_PAGE = "is_show_calendar_page";

    private static final String PREF_KEY_MONTH_TEXT_SIZE = "month_text_size";
    private static final String PREF_KEY_MONTH_TEXT_COLOR = "month_text_color";
    private static final String PREF_KEY_DATE_TEXT_SIZE = "date_text_size";
    private static final String PREF_KEY_DATE_TEXT_COLOR = "date_text_color";
    private static final String PREF_KEY_DATE_BACKGROUND_COLOR = "date_background_color";
    private static final String PREF_KEY_MONTH_TEXT_SIZE_4X4 = "month_text_size_4x4";
    private static final String PREF_KEY_MONTH_TEXT_COLOR_4X4 = "month_text_color_4x4";
    private static final String PREF_KEY_DATE_TEXT_SIZE_4X4 = "date_text_size_4x4";
    private static final String PREF_KEY_DATE_TEXT_COLOR_4X4 = "date_text_color_4x4";
    private static final String PREF_KEY_DATE_BACKGROUND_COLOR_4X4 = "date_background_color_4x4";

    private static final String[] ALL_PREF_KEYS = new String[]{
            PREF_KEY_TEXT_COLOR,
            PREF_KEY_BACKGROUND_COLOR,
            PREF_KEY_EVENT_TEXT_SIZE,
            PREF_KEY_TODAY_TEXT_COLOR,
            PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED,
            PREF_KEY_IS_SHOW_CALENDAR_PAGE,
            PREF_KEY_MONTH_TEXT_SIZE,
            PREF_KEY_MONTH_TEXT_COLOR,
            PREF_KEY_DATE_TEXT_SIZE,
            PREF_KEY_DATE_TEXT_COLOR,
            PREF_KEY_DATE_BACKGROUND_COLOR,
            PREF_KEY_MONTH_TEXT_SIZE_4X4,
            PREF_KEY_MONTH_TEXT_COLOR_4X4,
            PREF_KEY_DATE_TEXT_SIZE_4X4,
            PREF_KEY_DATE_TEXT_COLOR_4X4,
            PREF_KEY_DATE_BACKGROUND_COLOR_4X4
    };

    private static final int REQUEST_READ_CALENDAR = 297;
    private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private static final String TAG = "CalendarWidgetConfig";
    private static final HashMap<String, Integer> defaultValues = getDefaultValues();

    private final HashMap<String, Integer> mPendingColors = new HashMap<>();
    @Nullable
    private AlertDialog mActiveDialog;

    private static HashMap<String, Integer> getDefaultValues() {
        HashMap<String, Integer> defaults = new HashMap<>();
        defaults.put(PREF_KEY_TEXT_COLOR, Color.WHITE);
        defaults.put(PREF_KEY_BACKGROUND_COLOR, Color.TRANSPARENT);
        defaults.put(PREF_KEY_EVENT_TEXT_SIZE, 15);
        defaults.put(PREF_KEY_TODAY_TEXT_COLOR, Color.YELLOW);
        defaults.put(PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED, 10);
        defaults.put(PREF_KEY_IS_SHOW_CALENDAR_PAGE, 1);

        defaults.put(PREF_KEY_MONTH_TEXT_SIZE, 19);
        defaults.put(PREF_KEY_MONTH_TEXT_COLOR, Color.parseColor("#ffffff"));
        defaults.put(PREF_KEY_DATE_TEXT_SIZE, 32);
        defaults.put(PREF_KEY_DATE_TEXT_COLOR, Color.parseColor("#ffffff"));
        defaults.put(PREF_KEY_DATE_BACKGROUND_COLOR, Color.parseColor("#addae9"));

        defaults.put(PREF_KEY_MONTH_TEXT_SIZE_4X4, 22);
        defaults.put(PREF_KEY_MONTH_TEXT_COLOR_4X4, Color.parseColor("#ffffff"));
        defaults.put(PREF_KEY_DATE_TEXT_SIZE_4X4, 16);
        defaults.put(PREF_KEY_DATE_TEXT_COLOR_4X4, Color.parseColor("#ffffff"));
        defaults.put(PREF_KEY_DATE_BACKGROUND_COLOR_4X4, Color.parseColor("#e66551"));

        return defaults;
    }

    @Override
    public void onCreate(@Nullable Bundle icicle) {
        super.onCreate(icicle);

        Intent intent = getIntent();
        Bundle extras = intent != null ? intent.getExtras() : null;
        if (extras != null) {
            mAppWidgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        if (icicle != null) {
            Bundle savedColors = icicle.getBundle(STATE_PENDING_COLORS);
            if (savedColors != null) {
                for (String key : savedColors.keySet()) {
                    mPendingColors.put(key, savedColors.getInt(key));
                }
            }
        }

        setResult(RESULT_CANCELED);
        setContentView(R.layout.calendar_widget_configure);

        setEventTextSizeParamsAndListener();
        setupColorRow(R.id.rl_text_color, R.id.img_text_color, PREF_KEY_TEXT_COLOR);
        setupColorRow(R.id.rl_today_text_color, R.id.img_today_text_color, PREF_KEY_TODAY_TEXT_COLOR);
        setupColorRow(R.id.rl_background_color, R.id.img_background_color, PREF_KEY_BACKGROUND_COLOR);
        setNumberOfEventsDisplayedParamsAndListener();
        setIsShowCalendarSheetParamsAndListener();
        setMonthTextSizeParamsAndListener();
        setupColorRow(R.id.rl_month_text_color, R.id.img_month_text_color, getPrefKeyMonthTextColor(this, mAppWidgetId));
        setDateTextSizeParamsAndListener();
        setupColorRow(R.id.rl_date_text_color, R.id.img_date_text_color, getPrefKeyDateTextColor(this, mAppWidgetId));
        setupColorRow(R.id.rl_date_text_background_color, R.id.img_date_text_background_color, getPrefKeyDateBackgroundColor(this, mAppWidgetId));
        setAddUpgradeButtonParamsAndListener();

        if (icicle == null) {
            requestCalendarPermissions();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (!mPendingColors.isEmpty()) {
            Bundle colorsBundle = new Bundle();
            for (Map.Entry<String, Integer> entry : mPendingColors.entrySet()) {
                colorsBundle.putInt(entry.getKey(), entry.getValue());
            }
            outState.putBundle(STATE_PENDING_COLORS, colorsBundle);
        }
    }

    @Override
    protected void onDestroy() {
        dismissActiveDialog();
        super.onDestroy();
    }

    private void dismissActiveDialog() {
        if (mActiveDialog != null) {
            if (mActiveDialog.isShowing()) {
                mActiveDialog.dismiss();
            }
            mActiveDialog = null;
        }
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        applySystemBarInsets();
    }

    private void applySystemBarInsets() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || getWindow() == null) return;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            // AppTheme использует DarkActionBar с темным colorPrimaryDark (#303F9F) - иконки статус-бара светлые
            controller.setAppearanceLightStatusBars(false);
        }
        // Применяем отступы к ScrollView (clipToPadding="false"); верхний отступ уже обрабатывает ActionBarOverlayLayout
        View scrollRoot = findViewById(R.id.scroll_root);
        if (scrollRoot != null) {
            ViewCompat.setOnApplyWindowInsetsListener(scrollRoot, (v, windowInsets) -> {
                Insets bars = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
                int bottom = Math.max(bars.bottom, ime.bottom);
                v.setPadding(bars.left, 0, bars.right, bottom);
                return windowInsets;
            });
            ViewCompat.requestApplyInsets(scrollRoot);
        }
    }

    public static String getPrefKeyMonthTextSize(Context context, int appWidgetId) {
        return CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)
                ? PREF_KEY_MONTH_TEXT_SIZE_4X4 : PREF_KEY_MONTH_TEXT_SIZE;
    }

    public static String getPrefKeyMonthTextColor(Context context, int appWidgetId) {
        return CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)
                ? PREF_KEY_MONTH_TEXT_COLOR_4X4 : PREF_KEY_MONTH_TEXT_COLOR;
    }

    public static String getPrefKeyDateTextSize(Context context, int appWidgetId) {
        return CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)
                ? PREF_KEY_DATE_TEXT_SIZE_4X4 : PREF_KEY_DATE_TEXT_SIZE;
    }

    public static String getPrefKeyDateTextColor(Context context, int appWidgetId) {
        return CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)
                ? PREF_KEY_DATE_TEXT_COLOR_4X4 : PREF_KEY_DATE_TEXT_COLOR;
    }

    public static String getPrefKeyDateBackgroundColor(Context context, int appWidgetId) {
        return CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)
                ? PREF_KEY_DATE_BACKGROUND_COLOR_4X4 : PREF_KEY_DATE_BACKGROUND_COLOR;
    }

    private void setupColorRow(int rowId, int imageViewId, final String prefKey) {
        final ImageView img = findViewById(imageViewId);
        Integer pending = mPendingColors.get(prefKey);
        int initialColor = pending != null ? pending : loadPrefValue(this, mAppWidgetId, prefKey);
        mPendingColors.put(prefKey, initialColor);
        img.setBackgroundColor(initialColor);

        RelativeLayout row = findViewById(rowId);
        row.setOnClickListener(v -> {
            Integer current = mPendingColors.get(prefKey);
            int currentColor = current != null ? current : loadPrefValue(this, mAppWidgetId, prefKey);
            dismissActiveDialog();
            mActiveDialog = ColorPickerDialogHelper.show(this, currentColor, color -> {
                mPendingColors.put(prefKey, color);
                img.setBackgroundColor(color);
                img.invalidate();
            });
        });
    }

    private void setMonthTextSizeParamsAndListener() {
        EditText etMonthTextSize = findViewById(R.id.et_month_text_size);
        etMonthTextSize.setText(String.valueOf(loadPrefValue(this, mAppWidgetId, getPrefKeyMonthTextSize(this, mAppWidgetId))));
    }

    private void setDateTextSizeParamsAndListener() {
        EditText etDateTextSize = findViewById(R.id.et_date_text_size);
        etDateTextSize.setText(String.valueOf(loadPrefValue(this, mAppWidgetId, getPrefKeyDateTextSize(this, mAppWidgetId))));
    }

    private void setIsShowCalendarSheetParamsAndListener() {
        CheckBox cbxIsShowCalendarSheet = findViewById(R.id.cbx_is_show_calendar_sheet);
        cbxIsShowCalendarSheet.setChecked(loadPrefValue(this, mAppWidgetId, PREF_KEY_IS_SHOW_CALENDAR_PAGE) != 0);
        setCalendarSheetSettingsVisibility();
        cbxIsShowCalendarSheet.setOnCheckedChangeListener((buttonView, isChecked) -> setCalendarSheetSettingsVisibility());
    }

    private void setCalendarSheetSettingsVisibility() {
        LinearLayout llCalendarSheetSettings = findViewById(R.id.ll_calendar_sheet_settings);
        CheckBox cbxIsShowCalendarSheet = findViewById(R.id.cbx_is_show_calendar_sheet);
        llCalendarSheetSettings.setVisibility(cbxIsShowCalendarSheet.isChecked() ? View.VISIBLE : View.GONE);
    }

    private void requestCalendarPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.READ_CALENDAR)) {
            dismissActiveDialog();
            mActiveDialog = new AlertDialog.Builder(this)
                    .setMessage(R.string.read_calendar_rationale)
                    .setPositiveButton(android.R.string.ok, (d, w) -> ActivityCompat.requestPermissions(
                            this, new String[]{Manifest.permission.READ_CALENDAR}, REQUEST_READ_CALENDAR))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.READ_CALENDAR}, REQUEST_READ_CALENDAR);
        }
    }

    private void setEventTextSizeParamsAndListener() {
        EditText etTextSize = findViewById(R.id.et_events_text_size);
        etTextSize.setText(String.valueOf(loadPrefValue(this, mAppWidgetId, PREF_KEY_EVENT_TEXT_SIZE)));
    }

    private void setNumberOfEventsDisplayedParamsAndListener() {
        EditText etNumberOfEvents = findViewById(R.id.et_number_of_events_displayed);
        etNumberOfEvents.setText(String.valueOf(loadPrefValue(this, mAppWidgetId, PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED)));
    }

    private void setAddUpgradeButtonParamsAndListener() {
        Button addUpgradeButton = findViewById(R.id.add_upgrade_button);
        if (isItFirstConfiguration()) {
            addUpgradeButton.setText(getString(R.string.add_widget));
        }
        addUpgradeButton.setOnClickListener(v -> addUpgradeButtonOnClick());
        addUpgradeButton.setFocusable(true);
        addUpgradeButton.setFocusableInTouchMode(true);
        addUpgradeButton.requestFocus();
    }

    private int parsePositiveInt(EditText editText, int fallback, int min, int max) {
        try {
            int val = Integer.parseInt(editText.getText().toString().trim());
            return Math.max(min, Math.min(max, val));
        } catch (Exception e) {
            Log.w(TAG, "Invalid numeric input, using fallback", e);
            return fallback;
        }
    }

    private void saveColorFromImageView(int imageViewId, String prefKey) {
        Integer pending = mPendingColors.get(prefKey);
        if (pending != null) {
            savePrefValue(mAppWidgetId, prefKey, pending);
            return;
        }
        ImageView img = findViewById(imageViewId);
        if (img != null && img.getBackground() instanceof ColorDrawable) {
            savePrefValue(mAppWidgetId, prefKey, ((ColorDrawable) img.getBackground()).getColor());
        }
    }

    private void addUpgradeButtonOnClick() {
        EditText etNumberOfEvents = findViewById(R.id.et_number_of_events_displayed);
        int numberOfEvents = parsePositiveInt(etNumberOfEvents, defaultValues.get(PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED), 1, 100);
        savePrefValue(mAppWidgetId, PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED, numberOfEvents);

        EditText etEventTextSize = findViewById(R.id.et_events_text_size);
        int eventTextSize = parsePositiveInt(etEventTextSize, defaultValues.get(PREF_KEY_EVENT_TEXT_SIZE), 6, 72);
        savePrefValue(mAppWidgetId, PREF_KEY_EVENT_TEXT_SIZE, eventTextSize);

        saveColorFromImageView(R.id.img_text_color, PREF_KEY_TEXT_COLOR);
        saveColorFromImageView(R.id.img_today_text_color, PREF_KEY_TODAY_TEXT_COLOR);
        saveColorFromImageView(R.id.img_background_color, PREF_KEY_BACKGROUND_COLOR);

        CheckBox cbxIsShowCalendarSheet = findViewById(R.id.cbx_is_show_calendar_sheet);
        savePrefValue(mAppWidgetId, PREF_KEY_IS_SHOW_CALENDAR_PAGE, cbxIsShowCalendarSheet.isChecked() ? 1 : 0);

        String monthSizeKey = getPrefKeyMonthTextSize(this, mAppWidgetId);
        EditText etMonthTextSize = findViewById(R.id.et_month_text_size);
        savePrefValue(mAppWidgetId, monthSizeKey, parsePositiveInt(etMonthTextSize, defaultValues.get(monthSizeKey), 6, 72));
        saveColorFromImageView(R.id.img_month_text_color, getPrefKeyMonthTextColor(this, mAppWidgetId));

        String dateSizeKey = getPrefKeyDateTextSize(this, mAppWidgetId);
        EditText etDateTextSize = findViewById(R.id.et_date_text_size);
        savePrefValue(mAppWidgetId, dateSizeKey, parsePositiveInt(etDateTextSize, defaultValues.get(dateSizeKey), 6, 72));
        saveColorFromImageView(R.id.img_date_text_color, getPrefKeyDateTextColor(this, mAppWidgetId));
        saveColorFromImageView(R.id.img_date_text_background_color, getPrefKeyDateBackgroundColor(this, mAppWidgetId));

        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(this);
        AppWidgetProviderInfo info = appWidgetManager != null ? appWidgetManager.getAppWidgetInfo(mAppWidgetId) : null;
        if (info == null || info.provider == null) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }
        String providerClassName = info.provider.getClassName();
        if (providerClassName.equals(CalendarWidgetProvider.class.getName())) {
            CalendarWidgetProvider.updateAppWidget(this, appWidgetManager, mAppWidgetId, providerClassName);
        } else {
            CalendarWidgetProvider4x4.updateAppWidget(this, appWidgetManager, mAppWidgetId, providerClassName);
        }

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    }

    static void deletePrefs(Context context, int appWidgetId) {
        SharedPreferences.Editor prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        for (String key : ALL_PREF_KEYS) {
            prefs.remove(PREF_PREFIX_KEY + appWidgetId + key);
        }
        prefs.apply();
    }

    private boolean isItFirstConfiguration() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        return !prefs.contains(PREF_PREFIX_KEY + mAppWidgetId + PREF_KEY_TEXT_COLOR);
    }

    private void savePrefValue(int appWidgetId, String prefName, int value) {
        SharedPreferences.Editor prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        prefs.putInt(PREF_PREFIX_KEY + appWidgetId + prefName, value);
        prefs.apply();
    }

    public static int loadPrefValue(Context context, int appWidgetId, String prefName) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Integer defaultValue = defaultValues.get(prefName);
        return prefs.getInt(PREF_PREFIX_KEY + appWidgetId + prefName, defaultValue != null ? defaultValue : 0);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_READ_CALENDAR) {
            // При повороте экрана во время показа системного диалога Android присылает пустой grantResults
            if (grantResults.length == 0) {
                return;
            }
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                return;
            }
            if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.READ_CALENDAR)) {
                Toast.makeText(this, R.string.on_permissions_denied_permanently_msg, Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, R.string.on_permissions_denied_msg, Toast.LENGTH_LONG).show();
            }
        }
    }
}
