package com.rightdirection.calendarwidget;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Intent;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;

/**
 * Внутренняя прозрачная Activity-трамплин для открытия события календаря из виджета
 * без нарушений ограничений Background Activity Launch (Android 14-16).
 */
public class OpenEventActivity extends Activity {

    private static final String TAG = "OpenEventActivity";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        CalendarWidgetProvider.ensureCalendarObserverRegistered(this);

        Intent intent = getIntent();
        if (intent != null) {
            long eventId = intent.getLongExtra(CalendarWidgetProvider.EXTRA_EVENT_ID, -1L);
            long beginTime = intent.getLongExtra(CalendarWidgetProvider.EXTRA_EVENT_BEGIN, -1L);
            long endTime = intent.getLongExtra(CalendarWidgetProvider.EXTRA_EVENT_END, -1L);

            if (eventId != -1L) {
                Intent eventIntent = new Intent(Intent.ACTION_VIEW);
                eventIntent.setData(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId));
                if (beginTime > 0) {
                    eventIntent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginTime);
                }
                if (endTime > 0) {
                    eventIntent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endTime);
                }
                try {
                    startActivity(eventIntent);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(this, R.string.calendar_activity_not_found, Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.e(TAG, "Failed to open calendar event", e);
                }
            }
        }

        finish();
    }
}
