package com.bharatos.launcher.launcher.gestures

import com.bharatos.launcher.data.LauncherConfig

/**
 * Architecture v2.0 Part 14: Gesture Engine
 * Separates launcher gestures from Android system navigation zones and enforces permission boundaries.
 */
enum class BharatGestureTrigger {
    DOUBLE_TAP_HOME,
    SWIPE_DOWN_TOP_LEFT,
    SWIPE_DOWN_TOP_RIGHT,
    SWIPE_UP_BOTTOM,
    THREE_FINGER_SWIPE_DOWN,
    RIGHT_EDGE_INWARD_SWIPE,
    LEFT_EDGE_INWARD_SWIPE,
    STATUS_BAR_QUICK_SETTINGS
}

enum class BharatGestureAction(val labelEn: String, val labelBn: String) {
    OPEN_NOTIFICATION_CENTER("Notification Center", "নোটিফিকেশন সেন্টার"),
    OPEN_CONTROL_CENTER("Control Center", "কন্ট্রোল সেন্টার"),
    OPEN_SPOTLIGHT_SEARCH("Universal Search", "ইউনিভার্সাল সার্চ"),
    OPEN_APP_DRAWER("App Drawer", "অ্যাপ ড্রয়ার"),
    OPEN_EDGE_SIDEBAR("Smart Sidebar", "স্মার্ট সাইডবার"),
    OPEN_RECENTS("Recent Apps", "রিসেন্ট অ্যাপস"),
    LOCK_SCREEN("Lock Screen", "লক স্ক্রিন"),
    CAPTURE_SCREENSHOT("Screenshot", "স্ক্রিনশট"),
    NO_ACTION("Disabled", "বন্ধ")
}

data class GestureDispatchOutcome(
    val trigger: BharatGestureTrigger,
    val action: BharatGestureAction,
    val allowed: Boolean,
    val requiresAccessibilityService: Boolean = false,
    val guardrailReason: String? = null
)

object BharatGestureEngine {

    fun fromTopSwipeIndex(index: Int): BharatGestureAction = when (index) {
        0 -> BharatGestureAction.OPEN_NOTIFICATION_CENTER
        1 -> BharatGestureAction.OPEN_CONTROL_CENTER
        2 -> BharatGestureAction.OPEN_SPOTLIGHT_SEARCH
        else -> BharatGestureAction.OPEN_NOTIFICATION_CENTER
    }

    /**
     * Prevents the launcher from hijacking OS-reserved gesture-navigation exclusion bands:
     * - Bottom < 4% of screen height belongs strictly to System Home/Recents pill.
     * - Right/Left edge swipe must fall within mid-vertical band (15%..85% height) so it does not
     *   collide with bottom corner assistant or top status bar pull zones.
     */
    fun isSafeFromSystemNavigation(trigger: BharatGestureTrigger, normalizedPosition: Float): Boolean {
        return when (trigger) {
            BharatGestureTrigger.SWIPE_UP_BOTTOM -> normalizedPosition >= 0.04f
            BharatGestureTrigger.RIGHT_EDGE_INWARD_SWIPE,
            BharatGestureTrigger.LEFT_EDGE_INWARD_SWIPE -> normalizedPosition in 0.15f..0.85f
            BharatGestureTrigger.SWIPE_DOWN_TOP_LEFT,
            BharatGestureTrigger.SWIPE_DOWN_TOP_RIGHT -> normalizedPosition in 0.04f..0.60f
            else -> true
        }
    }

    fun resolveAction(
        trigger: BharatGestureTrigger,
        config: LauncherConfig,
        accessibilityActive: Boolean = false
    ): GestureDispatchOutcome {
        return when (trigger) {
            BharatGestureTrigger.DOUBLE_TAP_HOME -> {
                if (!config.doubleTapToLock) {
                    GestureDispatchOutcome(
                        trigger = trigger,
                        action = BharatGestureAction.NO_ACTION,
                        allowed = false,
                        guardrailReason = "Double-tap action disabled in settings"
                    )
                } else if (config.doubleTapLockMode == 0 && !accessibilityActive) {
                    GestureDispatchOutcome(
                        trigger = trigger,
                        action = BharatGestureAction.LOCK_SCREEN,
                        allowed = false,
                        requiresAccessibilityService = true,
                        guardrailReason = "Accessibility service required for hardware Screen Lock mode"
                    )
                } else {
                    GestureDispatchOutcome(
                        trigger = trigger,
                        action = BharatGestureAction.LOCK_SCREEN,
                        allowed = true
                    )
                }
            }

            BharatGestureTrigger.SWIPE_DOWN_TOP_LEFT -> GestureDispatchOutcome(
                trigger = trigger,
                action = fromTopSwipeIndex(config.swipeLeftDownAction),
                allowed = true
            )

            BharatGestureTrigger.SWIPE_DOWN_TOP_RIGHT -> GestureDispatchOutcome(
                trigger = trigger,
                action = fromTopSwipeIndex(config.swipeRightDownAction),
                allowed = true
            )

            BharatGestureTrigger.SWIPE_UP_BOTTOM -> GestureDispatchOutcome(
                trigger = trigger,
                action = BharatGestureAction.OPEN_APP_DRAWER,
                allowed = true
            )

            BharatGestureTrigger.THREE_FINGER_SWIPE_DOWN -> {
                if (config.threeFingerScreenshot) {
                    GestureDispatchOutcome(
                        trigger = trigger,
                        action = BharatGestureAction.CAPTURE_SCREENSHOT,
                        allowed = true
                    )
                } else {
                    GestureDispatchOutcome(
                        trigger = trigger,
                        action = BharatGestureAction.NO_ACTION,
                        allowed = false,
                        guardrailReason = "3-finger screenshot gesture disabled"
                    )
                }
            }

            BharatGestureTrigger.RIGHT_EDGE_INWARD_SWIPE -> GestureDispatchOutcome(
                trigger = trigger,
                action = BharatGestureAction.OPEN_EDGE_SIDEBAR,
                allowed = true
            )

            BharatGestureTrigger.LEFT_EDGE_INWARD_SWIPE -> GestureDispatchOutcome(
                trigger = trigger,
                action = if (config.bharatHubEnabled) BharatGestureAction.OPEN_NOTIFICATION_CENTER else BharatGestureAction.NO_ACTION,
                allowed = config.bharatHubEnabled,
                guardrailReason = if (!config.bharatHubEnabled) "Left -1 Hub disabled" else null
            )

            BharatGestureTrigger.STATUS_BAR_QUICK_SETTINGS -> GestureDispatchOutcome(
                trigger = trigger,
                action = BharatGestureAction.OPEN_CONTROL_CENTER,
                allowed = true
            )
        }
    }
}
