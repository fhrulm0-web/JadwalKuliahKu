# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to the flags specified
# in $ANDROID_HOME/tools/proguard/proguard-android-optimize.txt

# Room
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public void clearAllTables();
}
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt

# Keep `Companion` object fields of serializable classes
-keepclassmembers class * {
    static ** Companion;
}

# Keep `serializer()` on companion objects
-keepclassmembers class * {
    public static ** serializer(...);
}

# Keep `serializer()` on generated companion classes
-keepclassmembers class **$serializer {
    public static ** INSTANCE;
}
