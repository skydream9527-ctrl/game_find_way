# ============================================================================
# FindWay ProGuard / R8 規則
# ============================================================================

# --- 通用屬性 ---
# 保留註解、泛型簽名、內部類別資訊，反射與序列化皆依賴這些
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-keepattributes RuntimeVisibleParameterAnnotations, RuntimeInvisibleAnnotations, RuntimeInvisibleParameterAnnotations

# --- 專案代碼 ---
# 保守保留所有專案類別，避免 Koin 反射注入、序列化器生成與 Compose runtime 失敗
-keep class com.gameway.** { *; }

# --- Activity ---
-keep public class * extends android.app.Activity
-keep public class * extends androidx.appcompat.app.AppCompatActivity

# --- Kotlin Metadata ---
# 反射呼叫 Kotlin 函數時需要保留 @kotlin.Metadata 方法
-keepclassmembers class * {
    @kotlin.Metadata <methods>;
}

# --- kotlinx.serialization ---
# 保留 @Serializable 類別的 Companion 與生成的 $$serializer 類別
-keepclassmembers class **$Companion {
    *** Companion;
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }
-dontnote kotlinx.serialization.**

# --- Koin ---
# Koin 內部以反射建立實例，需保留其執行期類別
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# --- Coroutines ---
# 內部實作依賴 Java 8 特性，部分 warning 為良性
-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.coroutines.debug.**

# --- DataStore ---
# 純 Kotlin/Java 實作，無需特別 keep，但抑制 optimize 步驟的 note
-dontnote androidx.datastore.**
