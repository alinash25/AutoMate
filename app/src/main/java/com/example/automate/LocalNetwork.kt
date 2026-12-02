package com.example.automate

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val ANDROID_17 = 37

/**
 * Запитує доступ до локальної мережі на Android 17 і новіших.
 *
 * Backend запущено на ноутбуці (10.0.2.2 з емулятора або IP у Wi-Fi), а без
 * цього дозволу система не випускає запит із пристрою.
 */
fun Activity.requestLocalNetworkIfNeeded() {
    if (Build.VERSION.SDK_INT < ANDROID_17) return
    if (checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(arrayOf(LOCAL_NETWORK), 1)
    }
}
