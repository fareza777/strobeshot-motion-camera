# Project-specific rules only. AndroidX, CameraX, AdMob, Billing, and Compose ship
# their own consumer rules; broad manual keep rules are intentionally avoided so R8
# can remove unused code and keep the release artifact efficient.

# WorkManager initializes its generated Room database reflectively during app startup.
# The library consumer rule keeps the generated class name but not its required constructor.
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
