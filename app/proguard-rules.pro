# Keep cn.6tail lunar library classes intact under R8
-keep class com.nlf.calendar.** { *; }

# Keep Room entities & DAOs
-keep class com.crimsoncalendar.app.data.local.** { *; }

# Keep Widget providers & Receivers
-keep class com.crimsoncalendar.app.widget.** { *; }
-keep class com.crimsoncalendar.app.reminder.** { *; }
