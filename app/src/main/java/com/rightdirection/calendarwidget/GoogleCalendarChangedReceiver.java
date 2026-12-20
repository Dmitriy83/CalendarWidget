package com.rightdirection.calendarwidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// Отдельный "получатель" нужен для отслеживания изменений провайдера календаря на Android 8+
class GoogleCalendarChangedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        CalendarWidgetProvider.updateAllWidgetTypes(context.getApplicationContext());
    }
}
