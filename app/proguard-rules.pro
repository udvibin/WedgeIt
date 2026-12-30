# R8 Full Mode shrinking & flattening for tiny, fast release APKs
-repackageclasses 'w'
-allowaccessmodification

# Strip verbose/debug logging, Kotlin null-check string literals, and Compose trace/source metadata in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkNotNullParameter(java.lang.Object, java.lang.String);
    public static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
    public static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
    public static void checkExpressionValueIsNotNull(java.lang.Object, java.lang.String);
    public static void checkReturnedValueIsNotNull(java.lang.Object, java.lang.String);
    public static void checkFieldIsNotNull(java.lang.Object, java.lang.String);
}

-assumenosideeffects class androidx.compose.runtime.ComposerKt {
    public static void sourceInformation(androidx.compose.runtime.Composer, java.lang.String);
    public static void sourceInformationMarkerStart(androidx.compose.runtime.Composer, int, java.lang.String);
    public static void sourceInformationMarkerEnd(androidx.compose.runtime.Composer);
    public static void traceEventStart(int, int, int, java.lang.String);
    public static void traceEventEnd();
}

# kotlinx.serialization (required for R8 Full Mode)
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.udvibin.wedgeit.**$$serializer { *; }
-keepclassmembers class com.udvibin.wedgeit.** {
    *** Companion;
}
-keepclasseswithmembers class com.udvibin.wedgeit.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep enum com.udvibin.wedgeit.domain.** { *; }
-keep enum com.udvibin.wedgeit.diagnostics.** { *; }

# Keep WorkManager workers, internal Room database, & AppWidgetProviders / Receivers
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { <init>(); }
-keep class * extends androidx.work.CoroutineWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class * extends android.appwidget.AppWidgetProvider { <init>(); }
-keep class * extends android.content.BroadcastReceiver { <init>(); }

# Avoid R8 warnings for XML / optional annotations
-dontwarn java.lang.invoke.**
-dontwarn javax.xml.stream.**
