# ---------------------------------------------------------------------------
# khLink: R8 / ProGuard rules для release-сборки
# (isMinifyEnabled = true, isShrinkResources = true, proguard-android-optimize.txt)
# ---------------------------------------------------------------------------

# Аннотации и generic-сигнатуры читают Gson, Retrofit и Kotlin
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault, MethodParameters
-keepattributes *Annotation*

# ------------------------------- Gson --------------------------------------
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

-keepclassmembers,allowoptimization enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# DTO и конверт ответа разбираются Gson рефлексией (REST и WebSocket payload).
# Держим их целиком: это сотни маленьких классов, на размер APK влияет незначительно,
# зато release не падает на @SerializedName и вложенных data-классах.
-keep class com.example.khlink.core.data.remote.dto.** { *; }
-keep class com.example.khlink.core.network.ApiEnvelope { *; }
-keep class com.example.khlink.core.network.ApiErrorDto { *; }
-keep class com.example.khlink.core.network.MetaDto { *; }

# ------------------------------ Retrofit -----------------------------------
# R8 full mode не видит реализаций Retrofit-интерфейсов (они создаются Proxy).
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>

-keepclasseswithmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Generic-сигнатуры Call/Response/Continuation нужны Retrofit в full mode.
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# ------------------------- OkHttp / сеть -----------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# --------------------- LiveKit / WebRTC / JNA ------------------------------
# Потребительские правила LiveKit/JNA подключаются из AAR; здесь только
# подавляем предупреждения R8 о необязательных классах.
-dontwarn io.livekit.**
-dontwarn org.webrtc.**
-dontwarn com.sun.jna.**

# Сохраняем имена файлов и номера строк для читаемых stack trace в Crashlytics/логах
# (сам исходный код при этом не раскрывается).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
