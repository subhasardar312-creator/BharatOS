#include "bharat_boot_watchdog.h"

namespace bharat::boot {

BootHealthState BharatBootWatchdog::evaluateBootStart(const BootHealthState& persisted, const std::string& reason) {
    BootHealthState next = persisted;
    next.consecutiveFailures += 1;

    if (reason == "user_safe_mode") {
        next.safeModeRequested = true;
        next.lastStageReached = BootStage::SAFE_MODE;
        return next;
    }

    if (next.consecutiveFailures >= next.maxAllowedFailures + 2) {
        next.recoveryFallbackRequired = true;
        next.safeModeRequested = true;
        next.lastStageReached = BootStage::RECOVERY_MODE;
    } else if (next.consecutiveFailures >= next.maxAllowedFailures) {
        next.safeModeRequested = true;
        next.lastStageReached = BootStage::SAFE_MODE;
    } else {
        next.lastStageReached = BootStage::EARLY_INIT;
    }
    return next;
}

BootHealthState BharatBootWatchdog::markBootCompleted(const BootHealthState& current) {
    BootHealthState healthy = current;
    healthy.consecutiveFailures = 0;
    healthy.safeModeRequested = false;
    healthy.recoveryFallbackRequired = false;
    healthy.lastStageReached = BootStage::BOOT_COMPLETED;
    return healthy;
}

std::string BharatBootWatchdog::powerctlPropertyValue(PowerAction action) {
    switch (action) {
        case PowerAction::NORMAL_REBOOT: return "reboot";
        case PowerAction::RECOVERY_REBOOT: return "reboot,recovery";
        case PowerAction::BOOTLOADER_REBOOT: return "reboot,bootloader";
        case PowerAction::SAFE_MODE_REBOOT: return "reboot,safemode";
        case PowerAction::SHUTDOWN: return "shutdown,userrequested";
        case PowerAction::EMERGENCY_RESTART: return "reboot,emergency";
    }
    return "reboot";
}

}  // namespace bharat::boot
