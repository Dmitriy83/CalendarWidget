# Keep Parcelable creators
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep AppWidgetProvider subclasses referenced via Class.forName(providerClassName)
-keep class com.rightdirection.calendarwidget.CalendarWidgetProvider { *; }
-keep class com.rightdirection.calendarwidget.CalendarWidgetProvider4x4 { *; }
-keep class com.rightdirection.calendarwidget.POJOs.** { *; }
