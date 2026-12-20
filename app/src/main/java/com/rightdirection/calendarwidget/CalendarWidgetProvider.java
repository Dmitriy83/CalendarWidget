package com.rightdirection.calendarwidget;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.SparseArray;
import android.widget.RemoteViews;

import androidx.core.content.ContextCompat;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import static android.util.TypedValue.COMPLEX_UNIT_SP;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;

public class CalendarWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_ITEM_ON_CLICK = "com.rightdirection.calendarwidget.itemonclick";
    private static final String ACTION_DATE_SHEET_ON_CLICK = "com.rightdirection.calendarwidget.datesheetonclick";
    private static final String ACTION_SETTINGS_ON_CLICK = "com.rightdirection.calendarwidget.settingsonclick";
    private static final String PROVIDER_CHANGED = "android.intent.action.PROVIDER_CHANGED";
    public static final String ACTION_GOOGLE_CALENDAR_CHANGED = "com.rightdirection.calendarwidget.googlecalendarchanged";

    static final String EXTRA_EVENT_ID = "extra_event_id";
    static final String EXTRA_EVENT_BEGIN = "extra_event_begin";
    static final String EXTRA_EVENT_END = "extra_event_end";

    private static final String TAG = "CalendarWidgetProvider";
    private static final Object RECEIVER_LOCK = new Object();
    private static GoogleCalendarChangedReceiver mGoogleCalendarChangedReceiver;

    private static final Handler sMainHandler = new Handler(Looper.getMainLooper());
    private static final SparseArray<Runnable> sPendingRestores = new SparseArray<>();
    private static final SparseArray<PendingResult> sPendingResults = new SparseArray<>();

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // На телефоне может быть установлено несколько активных виджетов, поэтому обновим их все
        for (int appWidgetId : appWidgetIds) {
            if (appWidgetManager != null) {
                AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(appWidgetId);
                if (info != null && info.provider != null) {
                    updateAppWidget(context, appWidgetManager, appWidgetId, info.provider.getClassName());
                }
            }
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        // Когда пользователь удаляет виджет, удалим настройки, связанные с ним
        for (int appWidgetId : appWidgetIds) {
            cancelPendingRestore(appWidgetId);
            CalendarWidgetConfigureActivity.deletePrefs(context, appWidgetId);
        }
    }

    @Override
    public void onEnabled(Context context) {
        ensureCalendarObserverRegistered(context);
    }

    @Override
    public void onDisabled(Context context) {
        // Снимаем общий приемник только если не осталось активных виджетов обоих типов (4x1 и 4x4)
        AppWidgetManager widgetManager = AppWidgetManager.getInstance(context);
        if (widgetManager != null) {
            int[] ids4x1 = widgetManager.getAppWidgetIds(new ComponentName(context, CalendarWidgetProvider.class));
            int[] ids4x4 = widgetManager.getAppWidgetIds(new ComponentName(context, CalendarWidgetProvider4x4.class));
            if ((ids4x1 != null && ids4x1.length > 0) || (ids4x4 != null && ids4x4.length > 0)) {
                return;
            }
        }
        unregisterGoogleCalendarChangedReceiver(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        if (appWidgetManager != null) {
            AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(appWidgetId);
            if (info != null && info.provider != null) {
                updateAppWidget(context, appWidgetManager, appWidgetId, info.provider.getClassName());
            }
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;

        String action = intent.getAction();
        if (action.equalsIgnoreCase(ACTION_DATE_SHEET_ON_CLICK)) {
            int widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
            if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return;
            PendingResult pendingResult = goAsync();
            dateSheetOnClick(context, widgetId, pendingResult);
        } else if (action.equalsIgnoreCase(ACTION_GOOGLE_CALENDAR_CHANGED)) {
            updateAllWidgetTypes(context);
        } else if (action.equalsIgnoreCase(PROVIDER_CHANGED)) {
            updateAllWidgets(context, new ComponentName(context, getClass()));
        }
    }

    static void ensureCalendarObserverRegistered(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            synchronized (RECEIVER_LOCK) {
                if (mGoogleCalendarChangedReceiver != null) {
                    return;
                }
                IntentFilter filter = new IntentFilter();
                filter.addAction(Intent.ACTION_PROVIDER_CHANGED);
                filter.addDataScheme("content");
                filter.addDataAuthority("com.android.calendar", null);
                mGoogleCalendarChangedReceiver = new GoogleCalendarChangedReceiver();
                ContextCompat.registerReceiver(
                        context.getApplicationContext(),
                        mGoogleCalendarChangedReceiver,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED);
            }
        }
    }

    private static void unregisterGoogleCalendarChangedReceiver(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            synchronized (RECEIVER_LOCK) {
                if (mGoogleCalendarChangedReceiver != null) {
                    try {
                        context.getApplicationContext().unregisterReceiver(mGoogleCalendarChangedReceiver);
                    } catch (IllegalArgumentException ignored) {
                    } finally {
                        mGoogleCalendarChangedReceiver = null;
                    }
                }
            }
        }
    }

    static void updateAllWidgetTypes(Context context) {
        updateAllWidgets(context, new ComponentName(context, CalendarWidgetProvider.class));
        updateAllWidgets(context, new ComponentName(context, CalendarWidgetProvider4x4.class));
    }

    private static void updateAllWidgets(Context context, ComponentName componentName) {
        AppWidgetManager widgetManager = AppWidgetManager.getInstance(context);
        if (widgetManager == null) return;
        for (int widgetId : widgetManager.getAppWidgetIds(componentName)) {
            updateAppWidget(context, widgetManager, widgetId, componentName.getClassName());
        }
    }

    private static void cancelPendingRestore(int widgetId) {
        Runnable existingRunnable = sPendingRestores.get(widgetId);
        if (existingRunnable != null) {
            sMainHandler.removeCallbacks(existingRunnable);
            sPendingRestores.remove(widgetId);
        }
        PendingResult existingResult = sPendingResults.get(widgetId);
        if (existingResult != null) {
            sPendingResults.remove(widgetId);
            try {
                existingResult.finish();
            } catch (IllegalStateException ignored) {
            }
        }
    }

    private void dateSheetOnClick(Context context, final int widgetId, final PendingResult pendingResult) {
        final Context appContext = context.getApplicationContext();
        final AppWidgetManager widgetManager = AppWidgetManager.getInstance(appContext);
        if (widgetManager == null) {
            if (pendingResult != null) {
                pendingResult.finish();
            }
            return;
        }

        // Отменяем предыдущий отложенный возврат при быстром повторном нажатии
        cancelPendingRestore(widgetId);

        // Частичное обновление сохраняет все цвета, тексты, адаптер и PendingIntent-ы
        final RemoteViews showSettingsViews = getRemoteViews(appContext, widgetId);
        showSettingsViews.setViewVisibility(R.id.events, GONE);
        showSettingsViews.setViewVisibility(R.id.empty_view, GONE);
        showSettingsViews.setViewVisibility(R.id.rvSettings, VISIBLE);
        widgetManager.partiallyUpdateAppWidget(widgetId, showSettingsViews);

        Runnable restoreRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    if (sPendingRestores.get(widgetId) == this) {
                        sPendingRestores.remove(widgetId);
                    }
                    if (sPendingResults.get(widgetId) == pendingResult) {
                        sPendingResults.remove(widgetId);
                    }
                    AppWidgetProviderInfo info = widgetManager.getAppWidgetInfo(widgetId);
                    if (info != null && info.provider != null) {
                        // Полное обновление корректно восстановит видимость events / empty_view и скроет rvSettings
                        updateAppWidget(appContext, widgetManager, widgetId, info.provider.getClassName());
                    } else {
                        RemoteViews restoreViews = getRemoteViews(appContext, widgetId);
                        restoreViews.setViewVisibility(R.id.events, VISIBLE);
                        restoreViews.setViewVisibility(R.id.rvSettings, GONE);
                        widgetManager.partiallyUpdateAppWidget(widgetId, restoreViews);
                        widgetManager.notifyAppWidgetViewDataChanged(widgetId, R.id.events);
                    }
                } finally {
                    if (pendingResult != null) {
                        try {
                            pendingResult.finish();
                        } catch (IllegalStateException ignored) {
                        }
                    }
                }
            }
        };

        sPendingRestores.put(widgetId, restoreRunnable);
        if (pendingResult != null) {
            sPendingResults.put(widgetId, pendingResult);
        }
        sMainHandler.postDelayed(restoreRunnable, 1500);
    }

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager,
                                int appWidgetId, String providerClassName) {
        RemoteViews remoteViews = getRemoteViews(context, appWidgetId);

        // Установим цвет заднего фона всего виджета
        remoteViews.setInt(R.id.calendar, "setBackgroundColor",
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.PREF_KEY_BACKGROUND_COLOR));

        // Гарантируем исходную видимость списка и скрытие панели настроек
        remoteViews.setViewVisibility(R.id.rvSettings, GONE);
        remoteViews.setViewVisibility(R.id.events, VISIBLE);

        // Скроем страничку календаря при необходимости
        if (CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.PREF_KEY_IS_SHOW_CALENDAR_PAGE) == 0) {
            remoteViews.setViewVisibility(R.id.calendar_month, GONE);
            remoteViews.setViewVisibility(R.id.calendar_date, GONE);
            remoteViews.setViewVisibility(R.id.calendar_full_data, GONE);
            remoteViews.setViewVisibility(R.id.calendar_day_of_week, GONE);
            remoteViews.setViewVisibility(R.id.calendar_sheet_settings, VISIBLE);
        } else {
            remoteViews.setViewVisibility(R.id.calendar_month, VISIBLE);
            remoteViews.setViewVisibility(R.id.calendar_date, VISIBLE);
            remoteViews.setViewVisibility(R.id.calendar_full_data, VISIBLE);
            remoteViews.setViewVisibility(R.id.calendar_day_of_week, VISIBLE);
            remoteViews.setViewVisibility(R.id.calendar_sheet_settings, GONE);
        }

        setCalendarDataTexts(remoteViews, context, appWidgetId);
        setEventsList(remoteViews, context, appWidgetId);
        try {
            setCalendarDataSheetClick(remoteViews, context, appWidgetId, providerClassName);
        } catch (ClassNotFoundException e) {
            Log.e(TAG, "Unknown provider class: " + providerClassName, e);
        }
        setEventsListClick(remoteViews, context, appWidgetId);
        setSettingsButtonClick(remoteViews, context, appWidgetId);

        appWidgetManager.updateAppWidget(appWidgetId, remoteViews);
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.events);
    }

    private static RemoteViews getRemoteViews(Context context, final int widgetId) {
        if (isCalendarWidgetExpanded(context, widgetId)) {
            return new RemoteViews(context.getPackageName(), R.layout.calendar_widget_expanded);
        } else {
            return new RemoteViews(context.getPackageName(), R.layout.calendar_widget);
        }
    }

    static boolean isCalendarWidgetExpanded(Context context, int widgetId) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        String providerClassName = "";
        if (appWidgetManager != null) {
            AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(widgetId);
            if (info != null && info.provider != null) {
                providerClassName = info.provider.getClassName();
            }
        }
        return providerClassName.equals(CalendarWidgetProvider4x4.class.getName());
    }

    private static void setEventsList(RemoteViews remoteViews, Context context, int appWidgetId) {
        Intent intent = new Intent(context, CalendarWidgetService.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
        remoteViews.setRemoteAdapter(R.id.events, intent);
        remoteViews.setEmptyView(R.id.events, R.id.empty_view);
    }

    @SuppressLint("MutableImplicitPendingIntent")
    private static void setEventsListClick(RemoteViews remoteViews, Context context, int appWidgetId) {
        Intent listClickIntent = new Intent(context, OpenEventActivity.class);
        listClickIntent.setAction(ACTION_ITEM_ON_CLICK);
        listClickIntent.setData(Uri.parse("calendarwidget://event/" + appWidgetId));
        listClickIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags |= PendingIntent.FLAG_MUTABLE;
        }
        PendingIntent listClickPIntent = PendingIntent.getActivity(context, appWidgetId, listClickIntent, flags);
        remoteViews.setPendingIntentTemplate(R.id.events, listClickPIntent);
    }

    private static void setCalendarDataTexts(RemoteViews remoteViews, Context context, int appWidgetId) {
        Date currentDate = new Date(System.currentTimeMillis());
        String data = new SimpleDateFormat("d", Locale.getDefault()).format(currentDate);
        remoteViews.setTextViewText(R.id.calendar_date, data);

        DateFormatSymbols dateFormatSymbols = new DateFormatSymbols();
        if (Locale.getDefault().getLanguage().equals(new Locale("ru").getLanguage())) {
            dateFormatSymbols.setMonths(new String[]{"янв", "февр", "март", "апр", "май", "июнь", "июль", "авг", "сент", "окт", "нояб", "дек"});
        } else {
            dateFormatSymbols.setMonths(new String[]{"jan", "feb", "mar", "apr", "may", "june", "july", "aug", "sept", "oct", "nov", "dec"});
        }
        @SuppressLint("SimpleDateFormat") String month = new SimpleDateFormat("MMMM", dateFormatSymbols).format(currentDate);
        remoteViews.setTextViewText(R.id.calendar_month, month.toUpperCase(Locale.getDefault()));

        String fullData = new SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(currentDate);
        remoteViews.setTextViewText(R.id.calendar_full_data, fullData);
        String dayOfWeek = new SimpleDateFormat("EEEE", Locale.getDefault()).format(currentDate);
        remoteViews.setTextViewText(R.id.calendar_day_of_week, dayOfWeek);

        int monthId;
        int dateId;
        if (CalendarWidgetProvider.isCalendarWidgetExpanded(context, appWidgetId)) {
            monthId = R.id.calendar_full_data;
            dateId = R.id.calendar_day_of_week;
        } else {
            monthId = R.id.calendar_month;
            dateId = R.id.calendar_date;
        }
        remoteViews.setTextViewTextSize(monthId, COMPLEX_UNIT_SP,
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.getPrefKeyMonthTextSize(context, appWidgetId)));
        remoteViews.setTextColor(monthId,
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.getPrefKeyMonthTextColor(context, appWidgetId)));
        remoteViews.setTextViewTextSize(dateId, COMPLEX_UNIT_SP,
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.getPrefKeyDateTextSize(context, appWidgetId)));
        remoteViews.setTextColor(dateId,
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.getPrefKeyDateTextColor(context, appWidgetId)));
        remoteViews.setInt(dateId, "setBackgroundColor",
                CalendarWidgetConfigureActivity.loadPrefValue(context, appWidgetId, CalendarWidgetConfigureActivity.getPrefKeyDateBackgroundColor(context, appWidgetId)));
    }

    private static void setCalendarDataSheetClick(RemoteViews remoteViews, Context context, int appWidgetId, String providerClassName) throws ClassNotFoundException {
        Intent updateIntent = new Intent(context, getClassByName(providerClassName));
        updateIntent.setAction(ACTION_DATE_SHEET_ON_CLICK);
        updateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        PendingIntent updatePIntent = PendingIntent.getBroadcast(
                context, appWidgetId, updateIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        remoteViews.setOnClickPendingIntent(R.id.calendar_sheet, updatePIntent);
    }

    private static Class<?> getClassByName(String providerClassName) throws ClassNotFoundException {
        return Class.forName(providerClassName);
    }

    private static void setSettingsButtonClick(RemoteViews remoteViews, Context context, int appWidgetId) {
        Intent confIntent = new Intent(context, CalendarWidgetConfigureActivity.class);
        confIntent.setAction(ACTION_SETTINGS_ON_CLICK);
        confIntent.setData(Uri.parse("calendarwidget://configure/" + appWidgetId));
        confIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        confIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent btnSettingsClickPIntent = PendingIntent.getActivity(
                context, appWidgetId, confIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        remoteViews.setOnClickPendingIntent(R.id.btnSettings, btnSettingsClickPIntent);
    }
}
