#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace bharat::hal {

enum class PerfProfile {
    BALANCED = 0,
    GAMING_PERFORMANCE = 1,
    POWER_SAVE = 2,
    EMERGENCY_THERMAL = 3
};

struct CpuClusterTelemetry {
    int32_t cpuId = 0;
    int64_t curFreqKhz = 0;
    int64_t maxFreqKhz = 0;
    std::string governor;
};

struct ThermalZoneInfo {
    std::string type;
    double tempCelsius = 0.0;
    bool throttlingRecommended = false;
};

struct BatteryControllerStatus {
    bool kernelSysfsPresent = false;
    bool bypassChargingActive = false;
    int32_t maxChargeLimitPct = 100;
    double currentMilliAmps = 0.0;
    double temperatureCelsius = 0.0;
};

struct HardwareProbeSummary {
    std::vector<CpuClusterTelemetry> cpus;
    std::vector<ThermalZoneInfo> thermalZones;
    BatteryControllerStatus battery;
    int64_t memTotalKb = 0;
    int64_t memAvailableKb = 0;
    bool zramActive = false;
};

/**
 * Hardware Management & HAL Controller for BHARAT OS AOSP tree.
 * Reads kernel sysfs interfaces under sysfsRoot (defaults to "/sys", overrideable for unit tests)
 * and enforces thermal/power bounds strictly without fabricating unavailable sensors.
 */
class BharatHardwareHal {
public:
    explicit BharatHardwareHal(std::string sysfsRoot = "/sys", std::string procRoot = "/proc");

    std::vector<CpuClusterTelemetry> readCpuTelemetry(int maxCpus = 16) const;
    std::vector<ThermalZoneInfo> readThermalZones(double throttleThresholdC = 45.0) const;
    BatteryControllerStatus readBatteryControllerStatus() const;
    HardwareProbeSummary collectFullSummary() const;

    enum class SocPlatform {
        QUALCOMM_SNAPDRAGON = 0,
        MEDIATEK = 1,
        GOOGLE_TENSOR = 2,
        SAMSUNG_EXYNOS = 3,
        OTHER_ARM64 = 4
    };

    bool applyPerfProfile(PerfProfile profile) const;
    bool setBypassCharging(bool enable) const;
    bool validateHapticAmplitude(int amplitude) const;
    int clampDisplayBrightness(int rawLevel, int maxBrightness = 255) const;
    static SocPlatform classifySocPlatform(const std::string& hardwareTag);
    static bool isDeviceCertifiedForRomOta(int passedGates, bool bootloaderVerified, bool kernelSourceVerified);

private:
    std::string sysfsRoot_;
    std::string procRoot_;

    static bool readTextFile(const std::string& path, std::string& out);
    static bool writeTextFile(const std::string& path, const std::string& content);
    static std::string trim(const std::string& s);
};

}  // namespace bharat::hal
