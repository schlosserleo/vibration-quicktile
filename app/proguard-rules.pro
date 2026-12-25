# Keep Shizuku UserService entry point and its AIDL stub intact for reflection
-keep class org.twinkspace.vibrationtile.shizuku.SettingsUserService {
    *;
}
-keep class org.twinkspace.vibrationtile.ISettingsUserService** {
    *;
}
