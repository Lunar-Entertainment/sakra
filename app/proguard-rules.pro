# Preserve source file & line numbers for Play Console deobfuscated crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve game domain models & enums
-keep class com.lunar.sakra.model.** { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Google Play Games Services v2 & GMS interfaces
-keep class com.google.android.gms.games.** { *; }
-dontwarn com.google.android.gms.**

# Preserve DataStore & Kotlin reflection/coroutines metadata used at runtime
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}
