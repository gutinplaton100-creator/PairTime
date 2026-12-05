# PairTime 1.1

Android timetable app and home-screen widget.

## Widget
- Tap the blue refresh icon in the header to refresh the widget without opening the app. The icon remains in the header even when the widget is resized vertically.
- Tap the rest of the widget to open PairTime.
- Shows the current lesson or free time, minutes until the next lesson / end of current lesson, and today's or next study day's timetable.
- Updates at lesson start/end, after schedule import, when the phone restarts, and periodically through WorkManager. Android may defer background work, especially in battery saver mode.

## Notifications
- PairTime schedules a reminder 10 minutes before a lesson block.
- A second consecutive 45-minute half is treated as part of the same pair when it has the same subject and room and starts 10 minutes after the previous half ends. This avoids duplicate reminders for the second half.
- Old alarms are cleared and rebuilt after a schedule refresh/import so removed lessons do not leave stale reminders.
- Allow notifications when Android asks. Exact alarm access improves punctuality; if Android does not allow exact alarms, reminders may be delayed.

## CSV import
Header: `weekday,start,end,subject,room`

```csv
weekday,start,end,subject,room
MON,08:30,09:15,Разговоры о важном,424
MON,09:25,10:10,Проектирование и дизайн,424
```

Days: `MON`, `TUE`, `WED`, `THU`, `FRI`, `SAT`, `SUN`. Time format: 24-hour `HH:mm`. Do not put commas inside subject names.

## Build
GitHub Actions builds `app-debug.apk` and uploads it as `PairTime-debug-apk`.
