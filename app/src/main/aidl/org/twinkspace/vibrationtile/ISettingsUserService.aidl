package org.twinkspace.vibrationtile;

interface ISettingsUserService {
    // Shizuku reserved destroy transaction slot (FIRST_CALL_TRANSACTION + 16777114 = 16777115)
    void destroy() = 16777114;

    boolean putSystemInt(String key, int value) = 1;
    int getSystemInt(String key, int defaultValue) = 2;
}
