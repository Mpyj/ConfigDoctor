# Config Doctor

<p align="center">
  <img src="docs/images/config-doctor-intro-en.png" alt="Config Doctor - Your Configurations Deserve Better" width="100%">
</p>

<p align="center">
  <b>Your Configurations Deserve Better.</b>
</p>

<p align="center">
  Diagnose, analyze, and heal your proxy configurations with ease.
</p>

<p align="center">
  <a href="#english">English</a> •
  <a href="#فارسی">فارسی</a>
</p>

<p align="center">
  <a href="https://github.com/Mpyj/ConfigDoctor/releases">
    <img src="https://img.shields.io/github/v/release/Mpyj/ConfigDoctor?style=flat-square" alt="Latest Release">
  </a>
  <a href="https://github.com/Mpyj/ConfigDoctor">
    <img src="https://img.shields.io/github/stars/Mpyj/ConfigDoctor?style=flat-square" alt="GitHub Stars">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Mpyj%20Attribution%20License-blue?style=flat-square" alt="License">
  </a>
  <img src="https://img.shields.io/badge/Platform-Android-green?style=flat-square" alt="Android">
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square" alt="Kotlin">
</p>

---

# English

<a id="english"></a>

## Introduction

Tired of unstable proxy configurations, confusing connection tests, and manually searching for better IPs?

**Config Doctor** is an Android application designed to diagnose, analyze, and automatically improve proxy configurations.

Instead of relying on a single connectivity test, Config Doctor performs multiple diagnostic checks to identify potential connection problems.

Its advanced **Auto-Healing** system can generate alternative configurations using Cloudflare IP addresses, test different configurations, and select the best-performing result.

Whether you want to understand why a configuration is not working or find a better-performing alternative, Config Doctor makes the process easier.

## Features

### Smart Diagnosis

A multi-stage diagnostic system that evaluates different aspects of a configuration:

- **TCP Test:** Checks TCP connectivity.
- **TLS Test:** Evaluates TLS connectivity.
- **Real Delay:** Measures real connection delay using the Xray-based core.
- **Packet Loss:** Evaluates packet loss.
- **Jitter:** Measures variations in network delay.
- **Smart Routing:** Automatically identifies whether a configuration uses Cloudflare or a personal server. Based on the detected server type, the application selects an appropriate optimization approach.

### Auto-Healing

An advanced system that generates and evaluates alternative configurations using Cloudflare IP addresses.

The process includes:

1. **Alternative Port Testing:** Checks alternative ports on the current IP.
2. **IP Generation:** Generates 100 alternative IPv4 and IPv6 addresses.
3. **Parallel Testing:** Tests multiple configuration variations simultaneously.
4. **Compatibility Testing:** If the original configuration does not work, a more compatible configuration is tested.
5. **MTU Optimization:** Searches for a suitable MTU value for personal servers.
6. **Best Result Selection:** Compares the test results and selects the best-performing configuration.
7. **Successful IP Caching:** Stores successful IP addresses to make future healing operations faster.

> **Two-Stage Healing:** Config Doctor first tests configurations using their original settings, including advanced fingerprint and ALPN options. If the configuration fails, it tries a more compatible alternative, such as `fp=chrome`. This approach helps improve compatibility with clients such as v2rayNG and PattNG.

### Network Tools

A collection of network utilities for connection analysis and troubleshooting.

- **Speed Test:** Measures download and upload speeds using Cloudflare servers.
- **Website & IP Testing:** Displays DNS-resolved IP addresses, TCP RTT, port status, and HTTP response codes such as 403 and 503.
- **DNS Guide:** Recommends DNS servers based on response speed.

### User Interface & Experience

Designed to provide a clear and convenient experience.

- **Live Healing Cards:** Displays healing progress in real time with dedicated icons.
- **Quick Copy Snackbar:** Provides a QR Code viewing option after copying a healed configuration.
- **Consistent Theme Support:** Dark and Light themes work consistently across all screens, including onboarding and language selection.
- **Bilingual Interface:** Full Persian and English language support.
- **QR Code Tools:** Scan configuration QR codes and generate QR codes for healed configurations.
- **RTL & LTR Layouts:** Supports both right-to-left and left-to-right interfaces.

### Other Features

- Import configurations through subscription links.
- View previous diagnostic results through History.
- Dark and Light themes.
- Automatic theme switching based on time.
- Persian and English language support.

## Supported Protocols

- VLESS
- VMess
- Trojan

## How It Works

The following diagram illustrates the diagnostic and Auto-Healing workflow.

<p align="center">
  <img src="docs/images/config-doctor-workflow-en.png" alt="Config Doctor Workflow" width="100%">
</p>

## Works Alongside Your Favorite Clients

Config Doctor is designed to complement proxy clients such as:

- v2rayNG
- PattNG

These applications handle connections, while Config Doctor focuses on configuration diagnosis, analysis, and improvement.

**Config Doctor is not a replacement for your proxy client. It is a companion tool.**

## Privacy

Configuration processing and diagnostic operations are performed locally on your device.

Config Doctor does not require you to upload your configuration to a remote server for its core diagnostic and Auto-Healing workflow.

Network tests naturally communicate with their respective destination endpoints.

Always review the configurations and endpoints you choose to use.

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin 2.0.21 | Main programming language |
| Jetpack Compose | UI development |
| Material 3 | UI components |
| MVVM | Application architecture |
| Room | Local database |
| DataStore | Preferences storage |
| CameraX | Camera integration |
| Google ML Kit | QR code scanning |
| Java Networking APIs | TCP and HTTP operations |
| AndroidLibXrayLite | Xray-based core integration |
| GitHub Actions | Build automation |

## Project Structure

```text
app/src/main/java/com/configdoctor/
├── data/
├── diagnose/
│   ├── Diagnostician.kt
│   ├── TcpTester.kt
│   ├── TlsTester.kt
│   ├── PacketLossTester.kt
│   ├── XrayRealDelayTester.kt
│   ├── MtuTester.kt
│   ├── SniTester.kt
│   ├── PortScanner.kt
│   ├── SpeedTester.kt
│   ├── DnsTester.kt
│   └── CloudflareCleanIps.kt
├── model/
├── parser/
├── ui/
│   ├── components/
│   └── screens/
└── MainActivity.kt
```

## Download

Get the latest version from the GitHub Releases page.

**[Download Config Doctor](https://github.com/Mpyj/ConfigDoctor/releases)**

Available release packages may include:

- `app-arm64-v8a-release.apk`
- `app-armeabi-v7a-release.apk`
- `app-universal-release.apk`

Choose the package appropriate for your device. The Universal APK is a broadly packaged option, but compatibility may still depend on your Android version and device.

## Build from Source

### Requirements

- Android Studio
- JDK compatible with the project
- Android SDK
- Gradle Wrapper

### Clone the Repository

```bash
git clone https://github.com/Mpyj/ConfigDoctor.git
cd ConfigDoctor
```

### Build

On Linux and macOS:

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK will be generated in:

```text
app/build/outputs/apk/debug/
```

## Roadmap

- [x] Smart Diagnosis
- [x] Auto-Healing with Cloudflare IPs
- [x] Subscription Import
- [x] QR Code Scanner
- [x] Diagnostic History
- [x] Persian and English Support
- [x] Speed Test
- [x] Network Tools
- [x] MTU Testing
- [x] Two-Stage Healing
- [x] Successful IP Caching
- [ ] Additional Auto-Healing sources
- [ ] More diagnostic improvements
- [ ] Further UI and performance enhancements

## Contributing

Contributions, bug reports, and suggestions are welcome.

If you find a bug or have an idea for improving Config Doctor, feel free to open an issue.

- [Report a Bug](https://github.com/Mpyj/ConfigDoctor/issues)
- [Browse the Repository](https://github.com/Mpyj/ConfigDoctor)

## License

Config Doctor is distributed under the **Mpyj Attribution License v1.0**.

You are permitted to use, study, modify, and redistribute the project under the conditions specified in the [LICENSE](LICENSE) file.

Attribution to **Mpyj** and **Config Doctor** is required.

This is a custom attribution-based license and is not an OSI-approved Open Source License.

---

# فارسی

<a id="فارسی"></a>

<p align="center">
  <img src="docs/images/config-doctor-intro-fa.png" alt="دکتر کانفیگ - عیب‌یابی و ترمیم هوشمند کانفیگ‌ها" width="100%">
</p>

<p align="center">
  <b>کانفیگ‌های شما شایسته بهترین‌ها هستند.</b>
</p>

<p align="center">
  عیب‌یابی، تحلیل و ترمیم کانفیگ‌های پراکسی به ساده‌ترین شکل ممکن.
</p>

<p align="center">
  <a href="#english">English</a> •
  <a href="#فارسی">فارسی</a>
</p>

## معرفی

تا حالا کار با کانفیگ‌های ناپایدار، تست اتصال و پیدا کردن IPهای بهتر برات سخت بوده؟

**دکتر کانفیگ (Config Doctor)** یک اپلیکیشن اندرویدی برای عیب‌یابی، تحلیل و بهبود خودکار کانفیگ‌های پراکسی است.

این برنامه به‌جای تکیه بر یک تست ساده اتصال، چندین مرحله عیب‌یابی را اجرا می‌کند تا مشکلات احتمالی کانفیگ را شناسایی کند.

همچنین با استفاده از سیستم پیشرفته **Auto-Healing** می‌تواند نسخه‌های جایگزین مبتنی بر IPهای Cloudflare ایجاد و آن‌ها را آزمایش کند تا بهترین نتیجه را انتخاب کند.

چه بخواهی دلیل کار نکردن یک کانفیگ را پیدا کنی و چه بخواهی جایگزین بهتری برای آن داشته باشی، دکتر کانفیگ این فرایند را ساده‌تر می‌کند.

## قابلیت‌ها

### عیب‌یابی هوشمند (Smart Diagnosis)

سیستم عیب‌یابی چندمرحله‌ای برای بررسی بخش‌های مختلف اتصال:

- **TCP Test:** بررسی برقراری اتصال TCP.
- **TLS Test:** بررسی وضعیت اتصال TLS.
- **Real Delay:** اندازه‌گیری تأخیر واقعی اتصال با استفاده از هسته مبتنی بر Xray.
- **Packet Loss:** بررسی میزان ازدست‌رفتن بسته‌های شبکه.
- **Jitter:** اندازه‌گیری نوسانات تأخیر شبکه.
- **Smart Routing:** تشخیص خودکار نوع سرور و شناسایی اینکه کانفیگ از Cloudflare استفاده می‌کند یا روی سرور شخصی قرار دارد. بر اساس نوع سرور شناسایی‌شده، روش بهینه‌سازی مناسب انتخاب می‌شود.

### ترمیم خودکار (Auto-Healing)

سیستم پیشرفته ترمیم خودکار با استفاده از IPهای جایگزین Cloudflare، نسخه‌های مختلفی از کانفیگ ایجاد و عملکرد آن‌ها را بررسی می‌کند.

مراحل کار:

1. **تست پورت‌های جایگزین:** بررسی پورت‌های جایگزین روی IP فعلی.
2. **تولید IPهای جدید:** تولید ۱۰۰ آدرس جایگزین از خانواده IPv4 و IPv6.
3. **تست موازی:** آزمایش هم‌زمان نسخه‌های مختلف کانفیگ.
4. **تست سازگاری:** در صورت کار نکردن تنظیمات اصلی، نسخه سازگارتر کانفیگ نیز آزمایش می‌شود.
5. **بهینه‌سازی MTU:** پیدا کردن مقدار مناسب MTU برای سرورهای شخصی.
6. **انتخاب بهترین نتیجه:** مقایسه نتایج و انتخاب کانفیگ با بهترین عملکرد.
7. **کش کردن IPهای موفق:** ذخیره IPهای سالم برای سریع‌تر شدن ترمیم‌های بعدی.

> **ترمیم دو مرحله‌ای:** دکتر کانفیگ ابتدا کانفیگ را با تنظیمات اصلی خودش، از جمله گزینه‌های پیشرفته Fingerprint و ALPN، آزمایش می‌کند. اگر اتصال برقرار نشود، نسخه سازگارتر مانند `fp=chrome` را نیز بررسی می‌کند. این روش به افزایش سازگاری با کلاینت‌هایی مانند v2rayNG و PattNG کمک می‌کند.

### ابزارهای شبکه (Network Tools)

مجموعه‌ای از ابزارهای کاربردی برای بررسی وضعیت شبکه و عیب‌یابی اتصال:

- **Speed Test:** اندازه‌گیری سرعت دانلود و آپلود با استفاده از سرورهای Cloudflare.
- **تست سایت و IP:** نمایش IP حل‌شده توسط DNS، تأخیر TCP (TCP RTT)، وضعیت پورت و کدهای پاسخ HTTP مانند 403 و 503.
- **راهنمای DNS:** پیشنهاد DNSهای مناسب بر اساس سرعت پاسخ‌گویی.

### رابط کاربری و تجربه کاربری (UI/UX)

طراحی‌شده برای ارائه تجربه‌ای ساده، روان و قابل‌فهم:

- **کارت ترمیم زنده:** نمایش مراحل ترمیم به‌صورت لحظه‌ای همراه با آیکون‌های اختصاصی.
- **اسنک‌بار کپی سریع (Snackbar):** پس از کپی لینک کانفیگ ترمیم‌شده، امکان مشاهده QR Code فراهم می‌شود.
- **هماهنگی کامل تم:** پشتیبانی یکپارچه از تم تاریک و روشن در تمام صفحات، حتی صفحه انتخاب زبان و آنبوردینگ.
- **رابط کاربری دوزبانه:** پشتیبانی کامل از زبان فارسی و انگلیسی.
- **ابزارهای QR Code:** اسکن کانفیگ با QR Code و ساخت QR برای کانفیگ‌های ترمیم‌شده.
- **چیدمان RTL و LTR:** پشتیبانی از چیدمان راست‌چین و چپ‌چین.

### سایر امکانات

- واردکردن کانفیگ از طریق لینک Subscription.
- مشاهده نتایج تست‌های قبلی در بخش History.
- پوسته روشن و تاریک.
- تغییر خودکار پوسته بر اساس زمان.
- پشتیبانی از زبان فارسی و انگلیسی.

## پروتکل‌های پشتیبانی‌شده

- VLESS
- VMess
- Trojan

## نحوه عملکرد

نمودار زیر فرایند عیب‌یابی و ترمیم خودکار در دکتر کانفیگ را نمایش می‌دهد.

<p align="center">
  <img src="docs/images/config-doctor-workflow-fa.png" alt="نمودار فرایند عملکرد دکتر کانفیگ" width="100%">
</p>

## مکمل کلاینت‌های پراکسی

دکتر کانفیگ در کنار کلاینت‌هایی مانند موارد زیر قابل استفاده است:

- v2rayNG
- PattNG

این برنامه‌ها وظیفه مدیریت اتصال را بر عهده دارند؛ درحالی‌که دکتر کانفیگ روی عیب‌یابی، تحلیل و بهبود کانفیگ تمرکز می‌کند.

**دکتر کانفیگ جایگزین کلاینت پراکسی شما نیست؛ بلکه مکمل آن است.**

## حریم خصوصی

پردازش کانفیگ‌ها و عملیات عیب‌یابی در خود دستگاه شما انجام می‌شوند.

برای اجرای فرایند اصلی عیب‌یابی و Auto-Healing نیازی به بارگذاری کانفیگ روی سرور راه دور نیست.

البته تست‌های شبکه طبیعتاً با مقصدهای مربوط به خود ارتباط برقرار می‌کنند.

همیشه کانفیگ‌ها و مقصدهایی را که برای اتصال انتخاب می‌کنید بررسی کنید.

## فناوری‌های استفاده‌شده

| فناوری | کاربرد |
|---|---|
| Kotlin 2.0.21 | زبان اصلی برنامه‌نویسی |
| Jetpack Compose | توسعه رابط کاربری |
| Material 3 | کامپوننت‌های رابط کاربری |
| MVVM | معماری برنامه |
| Room | پایگاه داده محلی |
| DataStore | ذخیره تنظیمات |
| CameraX | دسترسی به دوربین |
| Google ML Kit | اسکن QR Code |
| Java Networking APIs | عملیات TCP و HTTP |
| AndroidLibXrayLite | یکپارچه‌سازی هسته مبتنی بر Xray |
| GitHub Actions | خودکارسازی فرایند Build |

## ساختار پروژه

```text
app/src/main/java/com/configdoctor/
├── data/
├── diagnose/
│   ├── Diagnostician.kt
│   ├── TcpTester.kt
│   ├── TlsTester.kt
│   ├── PacketLossTester.kt
│   ├── XrayRealDelayTester.kt
│   ├── MtuTester.kt
│   ├── SniTester.kt
│   ├── PortScanner.kt
│   ├── SpeedTester.kt
│   ├── DnsTester.kt
│   └── CloudflareCleanIps.kt
├── model/
├── parser/
├── ui/
│   ├── components/
│   └── screens/
└── MainActivity.kt
```

## دانلود

برای دریافت آخرین نسخه دکتر کانفیگ به صفحه Releases گیت‌هاب مراجعه کنید.

**[دانلود دکتر کانفیگ](https://github.com/Mpyj/ConfigDoctor/releases)**

نسخه‌های منتشرشده ممکن است شامل فایل‌های زیر باشند:

- `app-arm64-v8a-release.apk`
- `app-armeabi-v7a-release.apk`
- `app-universal-release.apk`

با توجه به دستگاه خود نسخه مناسب را انتخاب کنید. نسخه Universal بسته‌ای با پوشش گسترده‌تر است، اما سازگاری نهایی همچنان به نسخه اندروید و دستگاه شما بستگی دارد.

## ساخت از سورس

### پیش‌نیازها

- Android Studio
- نسخه سازگار JDK با پروژه
- Android SDK
- Gradle Wrapper

### دریافت پروژه

```bash
git clone https://github.com/Mpyj/ConfigDoctor.git
cd ConfigDoctor
```

### ساخت برنامه

در Linux و macOS:

```bash
./gradlew assembleDebug
```

در Windows:

```powershell
.\gradlew.bat assembleDebug
```

فایل APK نسخه Debug در مسیر زیر ساخته می‌شود:

```text
app/build/outputs/apk/debug/
```

## نقشه راه

- [x] عیب‌یابی هوشمند
- [x] ترمیم خودکار با IPهای Cloudflare
- [x] واردکردن Subscription
- [x] اسکن QR Code
- [x] تاریخچه نتایج عیب‌یابی
- [x] پشتیبانی از فارسی و انگلیسی
- [x] تست سرعت (Speed Test)
- [x] ابزارهای شبکه (Network Tools)
- [x] تست MTU
- [x] ترمیم دو مرحله‌ای
- [x] کش کردن IPهای موفق
- [ ] اضافه‌کردن منابع بیشتر برای Auto-Healing
- [ ] بهبود قابلیت‌های عیب‌یابی
- [ ] بهبودهای بیشتر در رابط کاربری و عملکرد

## مشارکت در پروژه

از مشارکت‌ها، گزارش باگ‌ها و پیشنهادهای شما استقبال می‌کنیم.

اگر مشکلی در برنامه پیدا کردید یا ایده‌ای برای بهتر شدن آن دارید، می‌توانید یک Issue در گیت‌هاب ثبت کنید.

- [گزارش مشکل](https://github.com/Mpyj/ConfigDoctor/issues)
- [مشاهده مخزن پروژه](https://github.com/Mpyj/ConfigDoctor)

## مجوز استفاده

دکتر کانفیگ تحت مجوز **Mpyj Attribution License v1.0** منتشر می‌شود.

استفاده، مطالعه، تغییر و بازنشر پروژه طبق شرایط مشخص‌شده در فایل [LICENSE](LICENSE) مجاز است.

ذکر نام **Mpyj** و **Config Doctor** الزامی است.

این مجوز یک مجوز سفارشی مبتنی بر الزام انتساب نام است و در دسته مجوزهای Open Source تأییدشده توسط OSI قرار نمی‌گیرد.

---

<p align="center">
  Made with ❤️ by <a href="https://github.com/Mpyj">Mpyj</a>
</p>

<p align="center">
  <a href="https://t.me/MpyjTelegram">Telegram</a> •
  <a href="https://x.com/Mpyj_X">X</a> •
  <a href="https://github.com/Mpyj">GitHub</a>
</p>

<p align="center">
  More to come.
</p>