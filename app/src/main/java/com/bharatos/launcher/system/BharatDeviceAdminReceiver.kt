package com.bharatos.launcher.system

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Optional BharatOS Device Administrator for instant hardware Screen Lock
 * without needing Accessibility if the user prefers Device Admin.
 */
class BharatDeviceAdminReceiver : DeviceAdminReceiver() {
    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context, BharatDeviceAdminReceiver::class.java)

        fun isActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                dpm.isAdminActive(componentName(context))
            } catch (_: Throwable) {
                false
            }
        }

        fun requestEnable(context: Context) {
            try {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName(context))
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Allow BharatOS to lock screen instantly from Control Center & Double-Tap."
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {}
        }

        fun lockScreenNow(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                if (dpm.isAdminActive(componentName(context))) {
                    dpm.lockNow()
                    true
                } else false
            } catch (_: Throwable) {
                false
            }
        }
    }
}
