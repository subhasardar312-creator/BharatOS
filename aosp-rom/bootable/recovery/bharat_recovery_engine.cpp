#include "bharat_recovery_engine.h"

#include <algorithm>
#include <cctype>

namespace bharat::recovery {

namespace {
std::string toLowerHex(std::string s) {
    std::transform(s.begin(), s.end(), s.begin(), [](unsigned char c) {
        return static_cast<char>(std::tolower(c));
    });
    return s;
}
}  // namespace

std::string BharatRecoveryEngine::inactiveSlot(const std::string& activeSlot) {
    return (activeSlot == "_a") ? "_b" : "_a";
}

AbSlotMetadata BharatRecoveryEngine::switchAndMarkPending(const AbSlotMetadata& current) {
    AbSlotMetadata next = current;
    next.activeSlot = inactiveSlot(current.activeSlot);
    next.activeSlotTriesRemaining = 3;
    return next;
}

OtaPayloadVerification BharatRecoveryEngine::verifyOtaEnvelope(
    const std::string& expectedSha256Hex,
    const std::string& actualSha256Hex,
    uint64_t newRollbackIndex,
    uint64_t currentRollbackIndex,
    uint64_t payloadBytes
) {
    OtaPayloadVerification v;
    const std::string exp = toLowerHex(expectedSha256Hex);
    const std::string act = toLowerHex(actualSha256Hex);
    v.sha256Matched = (exp.size() == 64 && exp == act);
    v.rollbackIndexValid = newRollbackIndex >= currentRollbackIndex;
    v.payloadSizeValid = payloadBytes >= 1024;
    return v;
}

}  // namespace bharat::recovery
