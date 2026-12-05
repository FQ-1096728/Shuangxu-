# 霜序 — 保留 Gson 反射所需的数据类字段
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.shuangxu.todo.data.** { *; }
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
