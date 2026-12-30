#include "bharat_hw_hal.h"

#include <algorithm>
#include <filesystem>
#include <fstream>
#include <sstream>

namespace fs = std::filesystem;

namespace bharat::hal {

BharatHardwareHal::BharatHardwareHal(std::string sysfsRoot, std::string procRoot)
    : sysfsRoot_(std::move(sysfsRoot)), procRoot_(std::move(procRoot)) {}

std::string BharatHardwareHal::trim(const std::string& s) {
    const auto first = s.find_first_not_of(" \t\r\n");
    if (first == std::string::npos) return "";
    const auto last = s.find_last_not_of(" \t\r\n");
    return s.substr(first, last - first + 1);
}

bool BharatHardwareHal::readTextFile(const std::string& path, std::string& out) {
    std::ifstream in(path);
    if (!in.is_open()) return false;
    std::ostringstream ss;
    ss << in.rdbuf();
    out = trim(ss.str());
    return !out.empty();
}

bool BharatHardwareHal::writeTextFile(const std::string& path, const std::string& content) {
    std::ofstream out(path, std::ios::trunc);
    if (!out.is_open()) return false;
    out << content;
    out.flush();
    return out.good();
}

std::vector<CpuClusterTelemetry> BharatHardwareHal::readCpuTelemetry(int maxCpus) const {
    std::vector<CpuClusterTelemetry> result;
    for (int cpu = 0; cpu < maxCpus; ++cpu) {
        const std::string base = sysfsRoot_ + "/devices/system/cpu/cpu" + std::to_string(cpu) + "/cpufreq";
        if (!fs::exists(base)) continue;

        CpuClusterTelemetry info;
        info.cpuId = cpu;
        std::string raw;
        if (readTextFile(base + "/scaling_cur_freq", raw)) {
            info.curFreqKhz = std::stoll(raw);
        }
        if (readTextFile(base + "/cpuinfo_max_freq", raw)) {
            info.maxFreqKhz = std::stoll(raw);
        }
        if (readTextFile(base + "/scaling_governor", raw)) {
            info.governor = raw;
        }
        result.push_back(std::move(info));
    }
    return result;
}

std::vector<ThermalZoneInfo> BharatHardwareHal::readThermalZones(double throttleThresholdC) const {
    std::vector<ThermalZoneInfo> zones;
    const std::string thermalBase = sysfsRoot_ + "/class/thermal";
    std::error_code ec;
    if (!fs::exists(thermalBase, ec)) return zones;

    for (const auto& entry : fs::directory_iterator(thermalBase, ec)) {
        const std::string name = entry.path().filename().string();
        if (name.rfind("thermal_zone", 0) != 0) continue;

        std::string type;
        std::string tempRaw;
        if (!readTextFile(entry.path().string() + "/temp", tempRaw)) continue;
        if (!readTextFile(entry.path().string() + "/type", type)) type = name;

        long milliC = 0;
        try {
            milliC = std::stol(tempRaw);
        } catch (...) {
            continue;
        }
        const double tempC = (std::abs(milliC) > 500) ? (milliC / 1000.0) : static_cast<double>(milliC);
        ThermalZoneInfo z;
        z.type = type;
        z.tempCelsius = tempC;
        z.throttlingRecommended = tempC >= throttleThresholdC;
        zones.push_back(std::move(z));
    }
    return zones;
}

BatteryControllerStatus BharatHardwareHal::readBatteryControllerStatus() const {
    BatteryControllerStatus st;
    const std::string batDir = sysfsRoot_ + "/class/power_supply/battery";
    if (!fs::exists(batDir)) return st;

    st.kernelSysfsPresent = true;
    std::string raw;
    if (readTextFile(batDir + "/input_suspend", raw)) {
        st.bypassChargingActive = (raw == "1");
    }
    if (readTextFile(batDir + "/charge_control_limit", raw)) {
        try { st.maxChargeLimitPct = std::clamp(std::stoi(raw), 50, 100); } catch (...) {}
    }
    if (readTextFile(batDir + "/current_now", raw)) {
        try { st.currentMilliAmps = std::stod(raw) / 1000.0; } catch (...) {}
    }
    if (readTextFile(batDir + "/temp", raw)) {
        try { st.temperatureCelsius = std::stod(raw) / 10.0; } catch (...) {}
    }
    return st;
}

HardwareProbeSummary BharatHardwareHal::collectFullSummary() const {
    HardwareProbeSummary summary;
    summary.cpus = readCpuTelemetry();
    summary.thermalZones = readThermalZones();
    summary.battery = readBatteryControllerStatus();

    std::ifstream mem(procRoot_ + "/meminfo");
    std::string line;
    while (std::getline(mem, line)) {
        if (line.rfind("MemTotal:", 0) == 0) {
            std::istringstream ss(line.substr(9));
            ss >> summary.memTotalKb;
        } else if (line.rfind("MemAvailable:", 0) == 0) {
            std::istringstream ss(line.substr(13));
            ss >> summary.memAvailableKb;
        }
    }
    summary.zramActive = fs::exists(sysfsRoot_ + "/block/zram0/disksize");
    return summary;
}

bool BharatHardwareHal::applyPerfProfile(PerfProfile profile) const {
    std::string targetGov = "schedutil";
    if (profile == PerfProfile::GAMING_PERFORMANCE) targetGov = "performance";
    else if (profile == PerfProfile::POWER_SAVE || profile == PerfProfile::EMERGENCY_THERMAL) targetGov = "powersave";

    bool anyApplied = false;
    for (int cpu = 0; cpu < 16; ++cpu) {
        const std::string govPath = sysfsRoot_ + "/devices/system/cpu/cpu" + std::to_string(cpu) + "/cpufreq/scaling_governor";
        if (fs::exists(govPath) && writeTextFile(govPath, targetGov)) {
            anyApplied = true;
        }
    }
    return anyApplied;
}

bool BharatHardwareHal::setBypassCharging(bool enable) const {
    const std::string suspendPath = sysfsRoot_ + "/class/power_supply/battery/input_suspend";
    if (!fs::exists(suspendPath)) return false;
    return writeTextFile(suspendPath, enable ? "1" : "0");
}

bool BharatHardwareHal::validateHapticAmplitude(int amplitude) const {
    return amplitude >= 1 && amplitude <= 255;
}

int BharatHardwareHal::clampDisplayBrightness(int rawLevel, int maxBrightness) const {
    const int safeMax = std::max(1, maxBrightness);
    return std::clamp(rawLevel, 1, safeMax);
}

BharatHardwareHal::SocPlatform BharatHardwareHal::classifySocPlatform(const std::string& hardwareTag) {
    std::string lower = hardwareTag;
    std::transform(lower.begin(), lower.end(), lower.begin(), [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    if (lower.find("qcom") != std::string::npos || lower.find("qualcomm") != std::string::npos || lower.find("snapdragon") != std::string::npos || lower.rfind("sm", 0) == 0) {
        return SocPlatform::QUALCOMM_SNAPDRAGON;
    }
    if (lower.find("mt") != std::string::npos || lower.find("mediatek") != std::string::npos || lower.find("dimensity") != std::string::npos) {
        return SocPlatform::MEDIATEK;
    }
    if (lower.find("tensor") != std::string::npos || lower.find("gs") != std::string::npos || lower.find("zuma") != std::string::npos) {
        return SocPlatform::GOOGLE_TENSOR;
    }
    if (lower.find("exynos") != std::string::npos || lower.find("s5e") != std::string::npos) {
        return SocPlatform::SAMSUNG_EXYNOS;
    }
    return SocPlatform::OTHER_ARM64;
}

bool BharatHardwareHal::isDeviceCertifiedForRomOta(int passedGates, bool bootloaderVerified, bool kernelSourceVerified) {
    return passedGates == 20 && bootloaderVerified && kernelSourceVerified;
}

}  // namespace bharat::hal
