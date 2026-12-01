# TDLib is reached through JNI and JSON, nothing to keep beyond our own classes.
-keep class com.draniktt.shadowgram.td.TdNative { *; }
-keep class com.draniktt.shadowgram.** { *; }
-dontwarn org.slf4j.**
