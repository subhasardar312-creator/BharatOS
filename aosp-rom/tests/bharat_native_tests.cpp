#include <cassert>
#include <cmath>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <string>

#include "bharat_boot_watchdog.h"
#include "bharat_hw_hal.h"
#include "bharat_recovery_engine.h"

namespace fs = std::filesystem;

static void writeMockFile(const fs::path& p, const std::string& content) {
    fs::create_directories(p.parent_path());
    std::ofstream out(p, std::ios::trunc);
    out << content;
}

int main() {
    const fs::path tmpRoot = fs::temp_directory_path() / "bharat_hal_test_root";
    fs::remove_all(tmpRoot);
    const fs::path sysRoot = tmpRoot / "sys";
    const fs::path procRoot = tmpRoot / "proc";

    // Mock sysfs & procfs hierarchy
    writeMockFile(sysRoot / "devices/system/cpu/cpu0/cpufreq/scaling_cur_freq", "1804800\n");
    writeMockFile(sysRoot / "devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq", "2400000\n");
    writeMockFile(sysRoot / "devices/system/cpu/cpu0/cpufreq/scaling_governor", "schedutil\n");
    writeMockFile(sysRoot / "class/thermal/thermal_zone0/type", "soc_thermal\n");
    writeMockFile(sysRoot / "class/thermal/thermal_zone0/temp", "48500\n");
    writeMockFile(sysRoot / "class/power_supply/battery/input_suspend", "0\n");
    writeMockFile(sysRoot / "class/power_supply/battery/charge_control_limit", "80\n");
    writeMockFile(sysRoot / "class/power_supply/battery/current_now", "-450000\n");
    writeMockFile(sysRoot / "class/power_supply/battery/temp", "345\n");
    writeMockFile(sysRoot / "block/zram0/disksize", "4294967296\n");
    writeMockFile(procRoot / "meminfo", "MemTotal:       8192000 kB\nMemAvailable:   4096000 kB\n");

    bharat::hal::BharatHardwareHal hal(sysRoot.string(), procRoot.string());
    const auto summary = hal.collectFullSummary();
    assert(summary.cpus.size() == 1);
    assert(summary.cpus[0].curFreqKhz == 1804800);
    assert(summary.cpus[0].governor == "schedutil");
    assert(summary.thermalZones.size() == 1);
    assert(std::abs(summary.thermalZones[0].tempCelsius - 48.5) < 0.01);
    assert(summary.thermalZones[0].throttlingRecommended);
    assert(summary.battery.kernelSysfsPresent);
    assert(!summary.battery.bypassChargingActive);
    assert(summary.battery.maxChargeLimitPct == 80);
    assert(std::abs(summary.battery.temperatureCelsius - 34.5) < 0.01);
    assert(summary.memTotalKb == 8192000);
    assert(summary.zramActive);

    assert(hal.applyPerfProfile(bharat::hal::PerfProfile::GAMING_PERFORMANCE));
    const auto afterGov = hal.readCpuTelemetry();
    assert(afterGov[0].governor == "performance");
    assert(hal.setBypassCharging(true));
    assert(hal.readBatteryControllerStatus().bypassChargingActive);
    assert(hal.validateHapticAmplitude(180));
    assert(!hal.validateHapticAmplitude(999));
    assert(hal.clampDisplayBrightness(500, 255) == 255);

    // Boot Watchdog tests
    bharat::boot::BootHealthState bh;
    bh = bharat::boot::BharatBootWatchdog::evaluateBootStart(bh, "cold_boot");
    assert(bh.consecutiveFailures == 1 && !bh.safeModeRequested);
    bh = bharat::boot::BharatBootWatchdog::evaluateBootStart(bh, "crash");
    bh = bharat::boot::BharatBootWatchdog::evaluateBootStart(bh, "crash");
    assert(bh.safeModeRequested && bh.lastStageReached == bharat::boot::BootStage::SAFE_MODE);
    bh = bharat::boot::BharatBootWatchdog::evaluateBootStart(bh, "crash");
    bh = bharat::boot::BharatBootWatchdog::evaluateBootStart(bh, "crash");
    assert(bh.recoveryFallbackRequired && bh.lastStageReached == bharat::boot::BootStage::RECOVERY_MODE);
    bh = bharat::boot::BharatBootWatchdog::markBootCompleted(bh);
    assert(bh.consecutiveFailures == 0 && bh.lastStageReached == bharat::boot::BootStage::BOOT_COMPLETED);
    assert(bharat::boot::BharatBootWatchdog::powerctlPropertyValue(bharat::boot::PowerAction::RECOVERY_REBOOT) == "reboot,recovery");
    assert(bharat::boot::BharatBootWatchdog::powerctlPropertyValue(bharat::boot::PowerAction::EMERGENCY_RESTART) == "reboot,emergency");

    // Recovery & A/B OTA Engine tests
    bharat::recovery::AbSlotMetadata slot;
    assert(bharat::recovery::BharatRecoveryEngine::inactiveSlot("_a") == "_b");
    auto nextSlot = bharat::recovery::BharatRecoveryEngine::switchAndMarkPending(slot);
    assert(nextSlot.activeSlot == "_b" && nextSlot.activeSlotTriesRemaining == 3);

    const std::string sha = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    auto okOta = bharat::recovery::BharatRecoveryEngine::verifyOtaEnvelope(sha, sha, 10, 9, 4096);
    assert(okOta.readyToInstall());
    auto rollbackOta = bharat::recovery::BharatRecoveryEngine::verifyOtaEnvelope(sha, sha, 8, 9, 4096);
    assert(!rollbackOta.readyToInstall());
    auto corruptOta = bharat::recovery::BharatRecoveryEngine::verifyOtaEnvelope(sha, "deadbeef", 10, 9, 4096);
    assert(!corruptOta.readyToInstall());

    // Multi-device chipset adaptation & 20-gate certification guard
    assert(bharat::hal::BharatHardwareHal::classifySocPlatform("mt6899_dimensity8450") == bharat::hal::BharatHardwareHal::SocPlatform::MEDIATEK);
    assert(bharat::hal::BharatHardwareHal::classifySocPlatform("qcom_sm8650") == bharat::hal::BharatHardwareHal::SocPlatform::QUALCOMM_SNAPDRAGON);
    assert(bharat::hal::BharatHardwareHal::classifySocPlatform("google_tensor_zuma") == bharat::hal::BharatHardwareHal::SocPlatform::GOOGLE_TENSOR);
    assert(bharat::hal::BharatHardwareHal::classifySocPlatform("exynos_s5e9945") == bharat::hal::BharatHardwareHal::SocPlatform::SAMSUNG_EXYNOS);
    assert(!bharat::hal::BharatHardwareHal::isDeviceCertifiedForRomOta(0, false, false));
    assert(bharat::hal::BharatHardwareHal::isDeviceCertifiedForRomOta(20, true, true));

    fs::remove_all(tmpRoot);
    std::cout << "ALL_NATIVE_BHARAT_C++_TESTS_PASSED" << std::endl;
    return 0;
}
