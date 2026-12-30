package com.bharatos.launcher.system

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Optional BharatOS Accessibility Service allowing instant hardware screen-off (GLOBAL_ACTION_LOCK_SCREEN)
 * on double-tap without disabling biometric fingerprint unlock (unlike legacy DeviceAdmin lockNow).
 */
class BharatLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No UI inspection performed — used strictly for GLOBAL_ACTION_LOCK_SCREEN on user double-tap.
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: BharatLockAccessibilityService? = null

        fun isRunning(context: Context): Boolean {
            if (instance != null) return true
            return try {
                val enabled = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ).orEmpty()
                enabled.contains("${context.packageName}/${BharatLockAccessibilityService::class.java.name}") ||
                    enabled.contains("${context.packageName}/.system.BharatLockAccessibilityService")
            } catch (_: Throwable) {
                false
            }
        }

        /** Locks the hardware screen immediately on Android 9+ if enabled; returns true on success. */
        fun lockHardwareScreen(): Boolean {
            val svc = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                } catch (_: Throwable) {
                    false
                }
            } else {
                false
            }
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {}
        }
    }
}
