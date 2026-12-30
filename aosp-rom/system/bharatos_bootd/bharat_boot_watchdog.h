#pragma once

#include <cstdint>
#include <string>

namespace bharat::boot {

enum class BootStage {
    EARLY_INIT = 0,
    INIT = 1,
    LATE_FS = 2,
    ZYGOTE_START = 3,
    SYSTEM_SERVER_READY = 4,
    BOOT_COMPLETED = 5,
    RECOVERY_MODE = 6,
    SAFE_MODE = 7
};

enum class PowerAction {
    NORMAL_REBOOT = 0,
    RECOVERY_REBOOT = 1,
    BOOTLOADER_REBOOT = 2,
    SAFE_MODE_REBOOT = 3,
    SHUTDOWN = 4,
    EMERGENCY_RESTART = 5
};

struct BootHealthState {
    int32_t consecutiveFailures = 0;
    int32_t maxAllowedFailures = 3;
    bool safeModeRequested = false;
    bool recoveryFallbackRequired = false;
    BootStage lastStageReached = BootStage::EARLY_INIT;
    std::string activeSlot = "_a";
};

/**
 * Boot Failure Detection & Startup State Machine for Bharat OS V3.0.
 * Tracks init stages, handles bootloop recovery escalation (Normal -> Safe Mode -> A/B Rollback / Recovery),
 * and maps privileged sys.powerctl reboot targets cleanly.
 */
class BharatBootWatchdog {
public:
    static BootHealthState evaluateBootStart(const BootHealthState& persisted, const std::string& reason);
    static BootHealthState markBootCompleted(const BootHealthState& current);
    static std::string powerctlPropertyValue(PowerAction action);
};

}  // namespace bharat::boot
