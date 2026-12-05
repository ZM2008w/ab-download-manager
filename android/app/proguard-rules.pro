# ============================================================
# AB Download Manager（自用版）R8 规则 —— 混淆 + 极限裁剪
# 目标：把包压到最小。代价是类名会变成 a/b/c，
# MT 里按名字找代码基本不可用了，这一点你已确认接受。
# ============================================================

# ---- 优化相关 ----
# 允许改动访问修饰符，R8 才能更彻底地内联与合并
-allowaccessmodification
# 所有被改名的类都塞进根包，去掉长包名的字符串开销
-repackageclasses ''


# ---- 保留必要属性，反射与序列化依赖它们 ----
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

# 注意：这里**故意不保留** SourceFile、LineNumberTable。
# 那两项是 dex 里的行号表和源文件名，纯调试用途，运行时用不到。
# 不写 -keepattributes 就等于让 R8 把它们剥掉，dex 会再小一点。
# 代价：万一崩了，堆栈只能定位到「哪个方法」，给不出第几行，
# 就算配合 mapping.txt 也还原不出行号。你确认接受。


# ---- kotlinx.serialization ----
# 序列化器名字一旦被改，运行时找不到 KSerializer，会直接崩
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer {
    *;
}
-keepclassmembers class ** {
    *** Companion;
}


# ---- 枚举 ----
# values() / valueOf() 靠反射，混淆后必须保留
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}


# ---- Parcelable ----
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}


# ---- 清单里声明的组件 ----
# AGP 会从 AndroidManifest 自动生成 keep 规则，这里显式写一遍兜底
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider


# ---- 第三方可选依赖：本项目没引入，只静默，避免构建因缺类失败 ----
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn kotlinx.parcelize.**

# ---- Immutables 注解（m3u8/HLS 解析库用）----
# io.lindstrom.m3u8 的模型类由 Immutables 注解处理器在编译期生成，
# 生成结果里仍带着 @Value.Default / @Value.Immutable 这些注解引用，
# 但注解包本身是 compileOnly，运行时根本不存在。
# 不静默的话 R8 会当成"缺类"直接中止构建（就是这次失败的原因）。
# 只影响缺类检查，不影响任何运行时行为。
-dontwarn org.immutables.**
