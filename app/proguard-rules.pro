# Keep data classes untuk Gson serialization
-keep class com.example.aichat.data.api.** { *; }
-keep class com.example.aichat.data.local.** { *; }

# Keep Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Keep OkHttp
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }

# Keep Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Keep Markwon
-keep class io.noties.markwon.** { *; }
-keep class io.noties.prism4j.** { *; }

# Keep Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep EncryptedSharedPreferences
-keep class androidx.security.crypto.** { *; }
