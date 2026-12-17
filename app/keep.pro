# WorkManager 2.x makes these by name with an empty constructor, and the shrinker of today removes one that nobody calls. Without this the widget stays empty.
-keepclassmembers class * extends androidx.work.InputMerger { <init>(); }
-keepclassmembers class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
# Glance finds what a press does by the name of the class.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
