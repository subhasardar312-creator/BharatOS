# Target Device Verification Matrix: OPPO Reno14 Pro 5G (`CPH2739`)

এই ডকুমেন্টে **OPPO Reno14 Pro 5G (`CPH2739`)** ডিভাইসের আসল যাচাইকৃত স্পেসিফিকেশন এবং কোন তথ্যগুলো এখনো যাচাই করা সম্ভব হয়নি (`UNVERIFIED / BLOCKED`), তা স্পষ্টভাবে আলাদা করা হয়েছে।

---

## ১. যাচাইকৃত হার্ডওয়্যার ও সফটওয়্যার তথ্য (Verified Specs)

| উপাদান | যাচাইকৃত মান (Verified) | সোর্স / মন্তব্য |
|---|---|---|
| **Model Number** | `CPH2739` (OPPO Reno14 Pro 5G) | Official OPPO Spec |
| **Shipped OS** | **ColorOS 15.0** (Android 15 base) | Official OPPO Spec |
| **SoC / CPU** | **MediaTek Dimensity 8450** (ARM64 `aarch64`) | Official OPPO Spec |
| **Display** | **6.83" (`17.35 cm`) AMOLED**, `1272 × 2800` (~450 ppi), **120Hz**, 3840Hz PWM, HDR10+ | Official OPPO Spec |
| **RAM & Storage** | **12 GB RAM + 256 GB / 512 GB UFS 3.1** (exact LPDDR gen `UNVERIFIED`) | Official OPPO Spec |
| **Battery & Charging** | **6200 mAh / 24.31 Wh typical**, `80W SUPERVOOC` wired charging | OPPO Official + 91Mobiles |
| **Rear Cameras** | Triple 50MP: 50MP Wide (f/1.8, OIS) + 50MP Ultra-wide (f/2.0) + 50MP 3.5x Telephoto | Official OPPO Spec |
| **Front Camera** | 50MP Autofocus | Official OPPO Spec |
| **Connectivity & SIM** | Dual Nano-SIM (`SIM 1 + SIM 2`, 5G/4G LTE), Wi-Fi 6 (`802.11ax`), Bluetooth 5.4, NFC, GNSS | Official OPPO Spec + 91Mobiles |
| **Biometrics & Sensors** | Under-display Fingerprint, Proximity, Ambient Light, Accelerometer, Gyroscope, Magnetometer | Official OPPO Spec |

---

## ২. Custom ROM / AOSP প্রস্তুতি — `UNVERIFIED` ও `BLOCKED` তালিকা

> **সতর্কতা:** নিচের আইটেমগুলো পাবলিকলি যাচাইকৃত না হওয়া পর্যন্ত `CPH2739` ফোনে Custom ROM ফ্ল্যাশ করার চেষ্টা করলে ফোন **Hard Brick** হতে পারে।

| AOSP / লো-লেভেল উপাদান | বর্তমান অবস্থা | কারণ / ব্যাখ্যা |
|---|---|---|
| **Exact Kernel Version String** | `UNVERIFIED` | পাবলিক স্পেকে দেওয়া নেই; আপনার নিজের ফোনে যাচাই করতে হবে। |
| **`oppo-source` Kernel Source (`CPH2739`)** | `UNVERIFIED` | GitHub-এ `CPH2739` মডেলের যাচাইকৃত official kernel source পাওয়া যায়নি। |
| **Device Tree & Dimensity 8450 Vendor Blobs** | `UNVERIFIED` | Camera HAL, Modem/RIL ও Fingerprint HAL-এর জন্য proprietary vendor blobs পাওয়া যায়নি। |
| **Custom Recovery (TWRP / OrangeFox)** | `UNVERIFIED` | `CPH2739`-এর জন্য যাচাইকৃত কোনো official custom recovery পাওয়া যায়নি। |
| **Bootloader Unlock Support** | `UNVERIFIED / BLOCKED` | OPPO/OnePlus/Realme MediaTek retail ডিভাইসগুলোতে official fastboot bootloader unlock সীমাবদ্ধ বা বন্ধ থাকে। |

---

## ৩. আপনার নিজের ফোনে Safe Read-Only চেক (Termux কমান্ড)

Termux-এ নিচের নিরাপদ কমান্ডগুলো চালিয়ে আপনি নিজের `CPH2739` ফোনের তথ্য নিজেই দেখতে পারেন (এতে ফোনের কোনো ক্ষতি বা পরিবর্তন হয় না):

```bash
getprop ro.product.model
getprop ro.build.version.release
getprop ro.hardware
uname -a
```
*(এই কমান্ডগুলো শুধু ফোনের মডেল, Android ভার্সন ও Linux কার্নেল স্ট্রিং স্ক্রিনে প্রিন্ট করে।)*

---

## ৪. এই মুহূর্তে `CPH2739` ফোনে কী কী চলে এবং কী চলে না

- **ফোনে সম্পূর্ণভাবে চলে (APK / App Layer):** Bharat Launcher v3.3, Custom Settings Hub, Control Center (Supported Android APIs + honest System Settings redirect), Bharat Phone/Contacts/Messages/Camera2/Gallery/Files/Browser/Notes/Recorder/Clock/Calendar/Calculator/Weather/Store/Security/Cloud Client/Device Care/Emergency ICE, এবং JVM Unit Tests।
- **ফোনে সম্ভব নয় (Privileged AOSP + Linux Desktop PC প্রয়োজন):** `boot.img` / `system.img` কম্পাইল (`mka`), Android NDK/HAL বাইনারি কম্পাইল (AndroidIDE NDK সাপোর্ট করে না), সরাসরি SELinux-সুরক্ষিত Mobile Data/NFC/Airplane Mode হ্যাক-বিহীন টগল, এবং Bootloader ফ্ল্যাশিং।
