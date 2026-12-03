# Appwrite uses reflection for model serialization.
-keep class io.appwrite.** { *; }
-keep class com.onesignal.** { *; }
-keepclassmembers class * { @com.google.gson.annotations.SerializedName <fields>; }
