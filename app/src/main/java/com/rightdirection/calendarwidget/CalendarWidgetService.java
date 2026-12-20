package com.rightdirection.calendarwidget;

import android.Manifest;
import android.appwidget.AppWidgetManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.CalendarContract;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import androidx.core.content.ContextCompat;

import com.rightdirection.calendarwidget.POJOs.CalendarEvent;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static android.util.TypedValue.COMPLEX_UNIT_SP;

/**
 * Сервис для отображения списка календаря. Его вызывает ListAdapter.
 */
public class CalendarWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new CalendarWidgetRemoteViewsFactory(this.getApplicationContext(), intent);
    }
}

/**
 * Фабрика для заполнения событий календаря
 */
class CalendarWidgetRemoteViewsFactory implements RemoteViewsService.RemoteViewsFactory {
    private static final long ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L;

    private volatile List<CalendarEvent> mData = new ArrayList<>();
    private final Context mContext;
    private final int mWidgetID;
    private int mTextColor;
    private int mTextSize;
    private int mNumberOfEventsDisplayed;
    private int mTodayTextColor;

    CalendarWidgetRemoteViewsFactory(Context context, Intent intent) {
        mContext = context;
        mWidgetID = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
    }

    @Override
    public void onCreate() {
        mData = new ArrayList<>();
    }

    private static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT);
    }

    @Override
    public void onDataSetChanged() {
        mTextColor = CalendarWidgetConfigureActivity.loadPrefValue(mContext, mWidgetID, CalendarWidgetConfigureActivity.PREF_KEY_TEXT_COLOR);
        mTextSize = CalendarWidgetConfigureActivity.loadPrefValue(mContext, mWidgetID, CalendarWidgetConfigureActivity.PREF_KEY_EVENT_TEXT_SIZE);
        mTodayTextColor = CalendarWidgetConfigureActivity.loadPrefValue(mContext, mWidgetID, CalendarWidgetConfigureActivity.PREF_KEY_TODAY_TEXT_COLOR);
        mNumberOfEventsDisplayed = CalendarWidgetConfigureActivity.loadPrefValue(mContext, mWidgetID, CalendarWidgetConfigureActivity.PREF_KEY_NUMBER_OF_EVENTS_DISPLAYED);

        if (BuildConfig.DEBUG && isEmulator()) {
            mData = getTestEventsList();
        } else {
            updateEvents();
        }
    }

    private List<CalendarEvent> getTestEventsList() {
        List<CalendarEvent> testEvents = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.MINUTE, 0);
        if (Locale.getDefault().getLanguage().equals(new Locale("ru").getLanguage())) {
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Позвонить родителям", 1));
            calendar.add(Calendar.DATE, 1);
            calendar.add(Calendar.HOUR, 3);
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Встреча с командой", 2));
            calendar.add(Calendar.DATE, 5);
            calendar.add(Calendar.HOUR, 3);
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Презентация", 3));
        } else {
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Call parents", 1));
            calendar.add(Calendar.DATE, 1);
            calendar.add(Calendar.HOUR, 3);
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Team meeting", 2));
            calendar.add(Calendar.DATE, 5);
            calendar.add(Calendar.HOUR, 3);
            testEvents.add(new CalendarEvent(calendar.getTimeInMillis(), calendar.getTimeInMillis(), "Presentation", 3));
        }
        return testEvents;
    }

    private void updateEvents() {
        List<CalendarEvent> freshData = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(mContext, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            mData = freshData;
            return;
        }

        long nowMillis = System.currentTimeMillis();
        Calendar endTime = Calendar.getInstance();
        endTime.setTimeInMillis(nowMillis);
        endTime.add(Calendar.MONTH, 12); // Считываем события за год вперед
        long endTimeInMillis = endTime.getTimeInMillis();

        // Расширяем левую границу на сутки, чтобы события "на весь день" (хранятся в UTC)
        // не выпадали ни в положительных, ни в отрицательных часовых поясах
        long queryStartMillis = nowMillis - ONE_DAY_MILLIS;

        String[] projection = new String[]{
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.ALL_DAY
        };
        final int EVENT_START_TIME_INDEX = 0;
        final int EVENT_END_TIME_INDEX = 1;
        final int EVENT_TITLE_INDEX = 2;
        final int EVENT_ID_INDEX = 3;
        final int EVENT_ALL_DAY_INDEX = 4;

        String selection = CalendarContract.Instances.END + " > ? AND "
                + CalendarContract.Instances.BEGIN + " <= ? AND "
                + CalendarContract.Instances.VISIBLE + " = 1";
        String[] selectionArgs = new String[]{
                String.valueOf(queryStartMillis),
                String.valueOf(endTimeInMillis)
        };
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC";

        Uri.Builder eventsUriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(eventsUriBuilder, queryStartMillis);
        ContentUris.appendId(eventsUriBuilder, endTimeInMillis);
        Uri eventsUri = eventsUriBuilder.build();

        Calendar localToday = Calendar.getInstance();
        int todayKey = toDayKey(localToday.get(Calendar.YEAR), localToday.get(Calendar.MONTH), localToday.get(Calendar.DAY_OF_MONTH));

        try (Cursor cursor = mContext.getContentResolver().query(eventsUri, projection, selection, selectionArgs, sortOrder)) {
            if (cursor != null) {
                int maxCount = Math.max(1, mNumberOfEventsDisplayed);
                while (cursor.moveToNext() && freshData.size() < maxCount) {
                    long begin = cursor.getLong(EVENT_START_TIME_INDEX);
                    long end = cursor.getLong(EVENT_END_TIME_INDEX);
                    boolean allDay = cursor.getInt(EVENT_ALL_DAY_INDEX) != 0;

                    if (allDay) {
                        // Для all-day событий время хранится в UTC (end эксклюзивен)
                        long inclusiveEnd = Math.max(begin, end - 1L);
                        Calendar utcEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                        utcEnd.setTimeInMillis(inclusiveEnd);
                        int eventEndDayKey = toDayKey(
                                utcEnd.get(Calendar.YEAR),
                                utcEnd.get(Calendar.MONTH),
                                utcEnd.get(Calendar.DAY_OF_MONTH));
                        if (eventEndDayKey < todayKey) {
                            continue;
                        }
                    } else {
                        if (end <= nowMillis) {
                            continue;
                        }
                    }

                    String title = cursor.getString(EVENT_TITLE_INDEX);
                    freshData.add(new CalendarEvent(
                            begin,
                            end,
                            title != null ? title : "",
                            cursor.getLong(EVENT_ID_INDEX),
                            allDay));
                }
            }
        } catch (SecurityException ignored) {
        }
        mData = freshData;
    }

    private static int toDayKey(int year, int month, int dayOfMonth) {
        return year * 10000 + month * 100 + dayOfMonth;
    }

    private String getDateString(long timeInMillis, boolean allDay) {
        Calendar today = Calendar.getInstance();
        int todayKey = toDayKey(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH));

        Calendar tomorrow = Calendar.getInstance();
        tomorrow.add(Calendar.DATE, 1);
        int tomorrowKey = toDayKey(tomorrow.get(Calendar.YEAR), tomorrow.get(Calendar.MONTH), tomorrow.get(Calendar.DAY_OF_MONTH));

        if (allDay) {
            TimeZone utc = TimeZone.getTimeZone("UTC");
            Calendar utcDate = Calendar.getInstance(utc);
            utcDate.setTimeInMillis(timeInMillis);
            int eventDayKey = toDayKey(
                    utcDate.get(Calendar.YEAR),
                    utcDate.get(Calendar.MONTH),
                    utcDate.get(Calendar.DAY_OF_MONTH));
            if (eventDayKey == todayKey) {
                return mContext.getString(R.string.today);
            }
            if (eventDayKey == tomorrowKey) {
                return mContext.getString(R.string.tomorrow);
            }
            SimpleDateFormat fmt = new SimpleDateFormat("d MMMM", Locale.getDefault());
            fmt.setTimeZone(utc);
            return fmt.format(utcDate.getTime());
        }

        Calendar date = Calendar.getInstance();
        date.setTimeInMillis(timeInMillis);
        int eventDayKey = toDayKey(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH));

        if (eventDayKey == todayKey) {
            return mContext.getString(R.string.today) + new SimpleDateFormat(" HH:mm", Locale.getDefault()).format(date.getTime());
        }
        if (eventDayKey == tomorrowKey) {
            return mContext.getString(R.string.tomorrow) + new SimpleDateFormat(" HH:mm", Locale.getDefault()).format(date.getTime());
        }
        return new SimpleDateFormat("d MMMM HH:mm", Locale.getDefault()).format(date.getTime());
    }

    @Override
    public void onDestroy() {
        mData = new ArrayList<>();
    }

    @Override
    public int getCount() {
        return mData.size();
    }

    @Override
    public RemoteViews getViewAt(int position) {
        List<CalendarEvent> snapshot = mData;
        if (position < 0 || position >= snapshot.size()) return null;

        CalendarEvent event = snapshot.get(position);
        if (event == null) return null;

        RemoteViews rView = new RemoteViews(mContext.getPackageName(), R.layout.event);

        String title = event.getTitle() != null ? event.getTitle() : "";
        rView.setTextViewText(R.id.tvEventText, getDateString(event.getStartTime(), event.isAllDay()) + " " + title);
        if (isToday(event.getStartTime(), event.getEndTime(), event.isAllDay())) {
            rView.setTextColor(R.id.tvEventText, mTodayTextColor);
        } else {
            rView.setTextColor(R.id.tvEventText, mTextColor);
        }

        rView.setTextViewTextSize(R.id.tvEventText, COMPLEX_UNIT_SP, mTextSize);

        // Передаем примитивные поля вместо Parcelable для надежной доставки через процесс лаунчера
        Intent clickIntent = new Intent();
        clickIntent.putExtra(CalendarWidgetProvider.EXTRA_EVENT_ID, event.getId());
        clickIntent.putExtra(CalendarWidgetProvider.EXTRA_EVENT_BEGIN, event.getStartTime());
        clickIntent.putExtra(CalendarWidgetProvider.EXTRA_EVENT_END, event.getEndTime());
        rView.setOnClickFillInIntent(R.id.tvEventText, clickIntent);

        return rView;
    }

    private boolean isToday(long startTime, long endTime, boolean allDay) {
        Calendar today = Calendar.getInstance();
        int todayKey = toDayKey(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH));

        if (allDay) {
            TimeZone utc = TimeZone.getTimeZone("UTC");
            Calendar utcStart = Calendar.getInstance(utc);
            utcStart.setTimeInMillis(startTime);
            int startKey = toDayKey(utcStart.get(Calendar.YEAR), utcStart.get(Calendar.MONTH), utcStart.get(Calendar.DAY_OF_MONTH));

            Calendar utcEnd = Calendar.getInstance(utc);
            utcEnd.setTimeInMillis(Math.max(startTime, endTime - 1L));
            int endKey = toDayKey(utcEnd.get(Calendar.YEAR), utcEnd.get(Calendar.MONTH), utcEnd.get(Calendar.DAY_OF_MONTH));
            return todayKey >= startKey && todayKey <= endKey;
        }

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(startTime);
        int startKey = toDayKey(startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH), startCal.get(Calendar.DAY_OF_MONTH));
        return startKey == todayKey;
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }

    @Override
    public long getItemId(int position) {
        List<CalendarEvent> snapshot = mData;
        if (position >= 0 && position < snapshot.size() && snapshot.get(position) != null) {
            CalendarEvent event = snapshot.get(position);
            // Комбинируем EVENT_ID и время начала, чтобы повторяющиеся события имели уникальные ID
            return (event.getId() * 31L) ^ event.getStartTime();
        }
        return position;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }
}
