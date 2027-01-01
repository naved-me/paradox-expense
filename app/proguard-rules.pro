# Keep Room & Glance classes intact for reflection/serialization
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keepclassmembers class * {
    @androidx.room.TypeConverter *;
}
