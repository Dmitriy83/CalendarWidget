package com.rightdirection.calendarwidget.POJOs;

import android.os.Parcel;
import android.os.Parcelable;

public class CalendarEvent implements Parcelable {
    private final long startTime;
    private final long endTime;
    private final String title;
    private final long id;
    private final boolean allDay;

    public CalendarEvent(long startTime, long endTime, String title, long id) {
        this(startTime, endTime, title, id, false);
    }

    public CalendarEvent(long startTime, long endTime, String title, long id, boolean allDay) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.title = title;
        this.id = id;
        this.allDay = allDay;
    }

    private CalendarEvent(Parcel in) {
        startTime = in.readLong();
        endTime = in.readLong();
        title = in.readString();
        id = in.readLong();
        allDay = in.readByte() != 0;
    }

    @SuppressWarnings("unused")
    public static final Creator<CalendarEvent> CREATOR = new Creator<CalendarEvent>() {
        @Override
        public CalendarEvent createFromParcel(Parcel in) {
            return new CalendarEvent(in);
        }

        @Override
        public CalendarEvent[] newArray(int size) {
            return new CalendarEvent[size];
        }
    };

    public long getStartTime() {
        return startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public String getTitle() {
        return title;
    }

    public long getId() {
        return id;
    }

    public boolean isAllDay() {
        return allDay;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(startTime);
        dest.writeLong(endTime);
        dest.writeString(title);
        dest.writeLong(id);
        dest.writeByte((byte) (allDay ? 1 : 0));
    }
}
