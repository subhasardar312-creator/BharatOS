#pragma once

#include <cstdint>
#include <string>

namespace bharat::recovery {

struct AbSlotMetadata {
    std::string activeSlot = "_a";
    bool slotABootable = true;
    bool slotBBootable = true;
    int32_t activeSlotTriesRemaining = 7;
    bool avbEnforcing = true;
};

struct OtaPayloadVerification {
    bool sha256Matched = false;
    bool rollbackIndexValid = false;
    bool payloadSizeValid = false;
    bool readyToInstall() const { return sha256Matched && rollbackIndexValid && payloadSizeValid; }
};

class BharatRecoveryEngine {
public:
    static std::string inactiveSlot(const std::string& activeSlot);
    static AbSlotMetadata switchAndMarkPending(const AbSlotMetadata& current);
    static OtaPayloadVerification verifyOtaEnvelope(
        const std::string& expectedSha256Hex,
        const std::string& actualSha256Hex,
        uint64_t newRollbackIndex,
        uint64_t currentRollbackIndex,
        uint64_t payloadBytes
    );
};

}  // namespace bharat::recovery
