# PHASE 1: Android Smartphone (OPPO Reno14 Pro 5G / CPH2739) থেকেই BHARAT OS Development Setup

> **লক্ষ্য:** আপনার কাছে এখন আলাদা Linux কম্পিউটার নেই—শুধুমাত্র **OPPO Reno14 Pro 5G (`CPH2739`)** ফোন আছে। তাই এই গাইডে কেবল সেই টুলগুলোই দেওয়া হলো যেগুলো সত্যিই Android ফোনে চলে। Desktop-only সফটওয়্যার (যেমন Android Studio) এখানে ব্যবহার করতে বলা হয়নি।

---

## ১. ফোনে কোন App লাগবে (এবং কোথা থেকে নামাবেন)

| টুল | কাজ | কোথা থেকে পাবেন | গুরুত্বপূর্ণ সতর্কতা |
|---|---|---|---|
| **Termux** | Linux টার্মিনাল, `git`, `openjdk-17`, `gradle`, ARM64 `aapt2` | **F-Droid** অথবা official **GitHub Releases (`termux/termux-app`)** | **Google Play Store-এর পুরোনো Termux ব্যবহার করবেন না** — ওতে প্যাকেজ আপডেট কাজ করে না। |
| **AndroidIDE** | ফোনে Kotlin/Java কোড লেখা, Gradle সিঙ্ক ও APK তৈরি করা | official **GitHub Releases (`AndroidIDEOfficial/AndroidIDE`)** | ARM64 Android ফোনে চলে এবং AGP 7.2+ / 8.x ও JDK 17/21 সাপোর্ট করে; তবে **on-device NDK C/C++ কম্পাইল করে না**। |
| **Android Studio** | Desktop IDE | শুধুমাত্র Windows / Linux / macOS | **Android ফোনে ইনস্টল বা চালানো যায় না।** |

---

## ২. ধাপে ধাপে Termux ও Build Tools সেটআপ (Screenshot-এর মতো গাইড)

### ধাপ ১: Termux ইনস্টল ও আপডেট করুন
১. ব্রাউজারে **F-Droid** (`f-droid.org`) বা **GitHub (`termux/termux-app`)** থেকে **Termux** `.apk` ডাউনলোড করে ইনস্টল করুন।
২. Termux খুলে নিচের কমান্ড দিন:
```bash
pkg update && pkg upgrade -y
termux-setup-storage
```
*(Storage permission চাইলে **Allow** করুন।)*

### ধাপ ২: Git, OpenJDK 17, Gradle ও ARM64 `aapt2` ইনস্টল করুন
```bash
pkg install -y git openssh openjdk-17 gradle aapt2
```
ইনস্টল ঠিক হয়েছে কি না দেখতে নিচের কমান্ড চালান:
```bash
git --version
java -version
gradle --version
which aapt2
```

### ধাপ ৩: ফোনের ARM64 `aapt2` ওভাররাইড সেট করা (খুবই জরুরি!)
Google Maven-এর সাধারণ `aapt2` ফাইলটি `x86_64` পিসির জন্য তৈরি—তাই ARM64 ফোনে সরাসরি Gradle চালালে `aapt2` ক্র্যাশ করে। এটি ঠিক করতে Termux-এর নিজস্ব ARM64 `aapt2` বসাতে হবে:

```bash
mkdir -p ~/.gradle
cat << 'EOF' >> ~/.gradle/gradle.properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
EOF
```

> **API 35 (`compileSdk = 35`) নোট:** Termux-এর বর্তমান `aapt2` বাইনারি কখনো কখনো API 35 রিসোর্স রিজেক্ট করলে শুধুমাত্র ফোনে লোকাল APK টেস্ট করার সময় `app/build.gradle.kts`-এ সাময়িকভাবে `compileSdk = 34` এবং `targetSdk = 34` ব্যবহার করবেন (মূল GitHub রিপোজিটরিতে পিসির/সার্ভারের জন্য `35` থাকবে)।

---

## ৩. Git এবং GitHub সেটআপ ও রিপোজিটরি ক্লোন করা

```bash
git config --global user.name "Your Name"
git config --global user.email "your-email@example.com"
```
GitHub-এ কোড push করার জন্য Personal Access Token (PAT) বা SSH key সেটআপ করে প্রোজেক্ট ক্লোন করুন:
```bash
cd ~
git clone https://github.com/subhasardar312-creator/BharatOS.git BharatOSLauncher
cd BharatOSLauncher
```

---

## ৪. AndroidIDE দিয়ে ফোনে Kotlin কোড দেখা ও APK Build করা

১. **AndroidIDE** ওপেন করুন -> **"Open existing project"** চাপুন -> `BharatOSLauncher` ফোল্ডার সিলেক্ট করুন।
২. ডান পাশের **Gradle Sync** আইকনে ট্যাপ করুন।
৩. APK বানানোর জন্য AndroidIDE টার্মিনাল বা Termux থেকে চালান:
```bash
gradle testDebugUnitTest assembleDebug --no-daemon
```
৪. সফল হলে APK পাওয়া যাবে:
`app/build/outputs/apk/debug/app-debug.apk`

---

## ৫. ফোনে BHARAT OS টেস্ট ও Default Home Launcher সেট করা (OPPO ColorOS 15)

১. ফোনের File Manager থেকে `app-debug.apk` ইনস্টল করুন (প্রথমবার **"Allow from this source"** অন করতে হবে)।
২. ফোনের **Settings -> Apps -> Default apps -> Home app** এ যান।
৩. সেখানে **Bharat OS** বেছে নিন। এখন হোম বাটন বা হোম জেসচার দিলেই **Bharat OS** সরাসরি চালু হবে!

> **সতর্কতা:** Android ফোনে নরমাল অ্যাপ লেয়ার থেকে ফোনের লো-লেভেল কার্নেল বা AOSP ROM (`system.img` / `boot.img`) ফ্ল্যাশ করা বা তৈরি করা যায় না। ভবিষতে পূর্ণাঙ্গ Custom ROM বিল্ড করার জন্য **কমপক্ষে 32GB+ RAM এবং 300GB+ SSD সহ x86_64 Linux Desktop PC (Ubuntu 22.04/24.04)** প্রয়োজন হবে।
