# Contributing to Config Doctor | مشارکت در کانفیگ دکتر

[English](#english) • [فارسی](#فارسی)

Thank you for your interest in contributing to **Config Doctor**!  
هر مشارکتی، از گزارش یک باگ کوچک تا پیاده‌سازی یک قابلیت جدید، به بهتر شدن این پروژه کمک می‌کند.

---

<a id="english"></a>

# English

## Welcome Contributors!

Thank you for considering contributing to **Config Doctor**.

We welcome contributions of all kinds, including bug reports, feature requests, documentation improvements, code contributions, and suggestions.

Before getting started, please take a moment to review the guidelines below. They help keep contributions organized, consistent, and easy to maintain.

## How to Contribute

### 1. Reporting Bugs

If you encounter a bug or unexpected behavior:

1. Search the [existing Issues](https://github.com/Mpyj/ConfigDoctor/issues) to make sure the problem has not already been reported.
2. If no matching issue exists, open a new issue.
3. Include as much relevant information as possible:

   - Device model and Android version
   - Config Doctor version
   - Steps to reproduce the issue
   - Expected behavior
   - Actual behavior
   - Screenshots or relevant logs, if available
   - A problematic configuration example, if appropriate and safe to share

Please avoid sharing private configuration links, credentials, or other sensitive information.

### 2. Suggesting Features

Have an idea that could improve Config Doctor?

1. Check existing Issues and discussions to avoid duplicate suggestions.
2. Open a new issue and use the `enhancement` label when available.
3. Describe the problem your idea addresses.
4. Explain your proposed solution and why it would be useful.

Clear and well-explained suggestions make it easier to evaluate and discuss new ideas.

### 3. Submitting Pull Requests

We welcome pull requests and appreciate every effort to improve the project.

Follow these steps to submit your changes:

1. Fork the repository.
2. Clone your fork to your local machine.
3. Create a new branch from `main`:

   ```bash
   git checkout -b feature/your-feature-name
   ```

4. Make your changes while following the project's coding guidelines.
5. Test your changes thoroughly on an Android device or emulator.
6. Commit your changes using a clear and descriptive commit message.
7. Push your branch to your fork.
8. Open a Pull Request against the `main` branch of the original repository.

**Branch naming examples:**

- `feature/add-new-diagnostic`
- `bugfix/fix-connection-test`
- `docs/update-readme`
- `refactor/improve-network-tools`

Please keep pull requests focused on a specific improvement whenever possible.

## Development Setup

### Requirements

To build and work on Config Doctor, you will need:

- [Android Studio](https://developer.android.com/studio) — Latest stable version recommended
- JDK 17
- Android SDK
- Gradle Wrapper (included in the repository)

### Clone the Repository

```bash
git clone https://github.com/Mpyj/ConfigDoctor.git
cd ConfigDoctor
```

### Build the Project

On Linux and macOS:

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The generated debug APK can be found in the app's build outputs.

## Coding Guidelines

To keep the codebase consistent and maintainable, please follow these guidelines:

- Follow the existing Kotlin coding conventions and project structure.
- Write clean, readable, and maintainable code.
- Use meaningful names for variables, functions, classes, and other components.
- Keep functions focused and reasonably small.
- Avoid unnecessary comments; add them when they clarify non-obvious logic.
- Avoid unrelated changes when working on a specific feature or bug fix.
- Make sure new UI elements follow the existing design and localization patterns.
- When adding new string resources, provide translations in both:
  - `values/strings.xml`
  - `values-fa/strings.xml`
- When modifying the Room database, implement the necessary migrations to preserve existing user data.
- Make sure your changes do not unintentionally break existing functionality.

## Pull Request Checklist

Before submitting your Pull Request, please verify the following:

- [ ] The project builds successfully without errors.
- [ ] I tested my changes on a real Android device or emulator.
- [ ] I followed the existing coding conventions.
- [ ] I kept my changes focused and relevant.
- [ ] I updated the documentation when necessary.
- [ ] I added both English and Persian translations when applicable.
- [ ] I handled Room database migrations when necessary.
- [ ] My commit messages are clear and descriptive.

## License and Attribution

By submitting a contribution to Config Doctor, you agree that your contributions will be distributed under the **Mpyj Attribution License v1.0**, in accordance with the project's licensing terms.

All existing copyright and attribution notices must be preserved.

Please review the project's `LICENSE` file before contributing.

## Questions and Support

If you have questions about contributing, need clarification, or want to discuss an idea, feel free to open an issue.

Thank you for helping make **Config Doctor** better!

**Every contribution matters.**

---

<a id="فارسی"></a>

# فارسی

## به جمع مشارکت‌کنندگان خوش آمدید!

از علاقه شما به مشارکت در پروژه **Config Doctor** سپاسگزاریم.

ما از انواع مشارکت‌ها استقبال می‌کنیم؛ از گزارش باگ و پیشنهاد قابلیت‌های جدید گرفته تا بهبود مستندات، توسعه کد و ارائه ایده‌های کاربردی.

پیش از شروع، لطفاً راهنمای زیر را مطالعه کنید تا مشارکت‌ها با نظم و هماهنگی بیشتری انجام شوند.

## چگونه مشارکت کنیم؟

### ۱. گزارش باگ (Bug Report)

اگر با یک باگ یا رفتار غیرمنتظره در برنامه مواجه شدید:

۱. ابتدا [Issues موجود](https://github.com/Mpyj/ConfigDoctor/issues) را بررسی کنید تا مطمئن شوید مشکل قبلاً گزارش نشده است.

۲. اگر گزارش مشابهی وجود نداشت، یک Issue جدید ایجاد کنید.

۳. تا حد امکان اطلاعات زیر را در گزارش خود قرار دهید:

- مدل دستگاه و نسخه اندروید
- نسخه Config Doctor
- مراحل بازتولید مشکل
- رفتار مورد انتظار
- رفتار واقعی برنامه
- اسکرین‌شات یا لاگ‌های مرتبط، در صورت وجود
- نمونه‌ای از کانفیگ مشکل‌دار، در صورت مناسب و امن بودن برای اشتراک‌گذاری

لطفاً از انتشار لینک‌های خصوصی کانفیگ، اطلاعات ورود یا سایر داده‌های حساس خودداری کنید.

### ۲. پیشنهاد قابلیت جدید (Feature Request)

ایده‌ای برای بهتر شدن Config Doctor دارید؟

۱. ابتدا Issues و بحث‌های موجود را بررسی کنید تا پیشنهاد تکراری ثبت نشود.

۲. یک Issue جدید ایجاد کنید و در صورت امکان از برچسب `enhancement` استفاده کنید.

۳. مشکلی را که قابلیت پیشنهادی شما برطرف می‌کند، توضیح دهید.

۴. راه‌حل پیشنهادی خود و دلیل مفید بودن آن را شرح دهید.

هرچه پیشنهاد شما دقیق‌تر و واضح‌تر باشد، بررسی و ارزیابی آن آسان‌تر خواهد بود.

### ۳. ارسال Pull Request

ما از Pull Requestها استقبال می‌کنیم و برای تمام تلاش‌هایی که به بهبود پروژه کمک می‌کنند ارزش قائلیم.

برای ارسال تغییرات خود مراحل زیر را دنبال کنید:

۱. مخزن را Fork کنید.

۲. نسخه Fork شده را روی سیستم خود Clone کنید.

۳. از شاخه `main` یک شاخه جدید ایجاد کنید:

   ```bash
   git checkout -b feature/your-feature-name
   ```

۴. تغییرات موردنظر خود را با رعایت دستورالعمل‌های کدنویسی پروژه اعمال کنید.

۵. تغییرات را به‌طور کامل روی یک دستگاه اندرویدی واقعی یا شبیه‌ساز تست کنید.

۶. با یک پیام واضح و توصیفی Commit کنید.

۷. شاخه خود را به مخزن Fork شده Push کنید.

۸. یک Pull Request به شاخه `main` مخزن اصلی ارسال کنید.

**نمونه‌هایی از نام‌گذاری شاخه‌ها:**

- `feature/add-new-diagnostic`
- `bugfix/fix-connection-test`
- `docs/update-readme`
- `refactor/improve-network-tools`

تا حد امکان، هر Pull Request را به یک تغییر یا بهبود مشخص و مرتبط محدود کنید.

## راه‌اندازی محیط توسعه

### پیش‌نیازها

برای توسعه و Build پروژه به موارد زیر نیاز دارید:

- [Android Studio](https://developer.android.com/studio) — ترجیحاً آخرین نسخه پایدار
- JDK 17
- Android SDK
- Gradle Wrapper (موجود در مخزن پروژه)

### دریافت مخزن پروژه

```bash
git clone https://github.com/Mpyj/ConfigDoctor.git
cd ConfigDoctor
```

### ساخت پروژه

در Linux و macOS:

```bash
./gradlew assembleDebug
```

در Windows:

```powershell
.\gradlew.bat assembleDebug
```

فایل APK نسخه Debug در مسیر خروجی Build برنامه قرار می‌گیرد.

## دستورالعمل‌های کدنویسی

برای حفظ یکپارچگی و نگهداری آسان‌تر کد، لطفاً موارد زیر را رعایت کنید:

- از استانداردهای کدنویسی Kotlin و ساختار فعلی پروژه پیروی کنید.
- کدی تمیز، خوانا و قابل نگهداری بنویسید.
- برای متغیرها، توابع، کلاس‌ها و سایر اجزای برنامه نام‌های معنادار انتخاب کنید.
- توابع را تا حد امکان کوچک و متمرکز نگه دارید.
- از کامنت‌های غیرضروری خودداری کنید؛ اما برای توضیح منطق‌های پیچیده یا غیرقابل‌تشخیص از کامنت استفاده کنید.
- هنگام کار روی یک قابلیت یا باگ مشخص، از اعمال تغییرات نامرتبط خودداری کنید.
- مطمئن شوید عناصر رابط کاربری جدید با طراحی و الگوی چندزبانه فعلی برنامه هماهنگ هستند.
- در صورت اضافه کردن String Resource جدید، ترجمه فارسی و انگلیسی آن را در هر دو مسیر زیر قرار دهید:
  - `values/strings.xml`
  - `values-fa/strings.xml`
- در صورت تغییر دیتابیس Room، Migrationهای لازم را پیاده‌سازی کنید تا اطلاعات قبلی کاربران حفظ شود.
- اطمینان حاصل کنید که تغییرات شما عملکرد قابلیت‌های موجود را به‌صورت ناخواسته مختل نمی‌کنند.

## چک‌لیست ارسال Pull Request

پیش از ارسال Pull Request، موارد زیر را بررسی کنید:

- [ ] پروژه بدون خطا Build می‌شود.
- [ ] تغییرات را روی یک دستگاه اندرویدی واقعی یا شبیه‌ساز تست کرده‌ام.
- [ ] استانداردهای کدنویسی پروژه را رعایت کرده‌ام.
- [ ] تغییرات من متمرکز و مرتبط هستند.
- [ ] در صورت نیاز، مستندات پروژه را به‌روزرسانی کرده‌ام.
- [ ] در صورت نیاز، ترجمه‌های فارسی و انگلیسی را اضافه کرده‌ام.
- [ ] در صورت نیاز، Migrationهای دیتابیس Room را مدیریت کرده‌ام.
- [ ] پیام Commitهای من واضح و توصیفی هستند.

## مجوز و انتساب (License and Attribution)

با ارسال مشارکت برای پروژه Config Doctor، موافقت می‌کنید که مشارکت‌های شما مطابق با شرایط مجوز پروژه، تحت **Mpyj Attribution License v1.0** منتشر شوند.

تمام اطلاعیه‌های مربوط به حق نشر و انتساب موجود باید حفظ شوند.

لطفاً پیش از مشارکت، فایل `LICENSE` پروژه را مطالعه کنید.

## پرسش‌ها و پشتیبانی

اگر درباره مشارکت در پروژه سؤالی دارید، به توضیح بیشتری نیاز دارید یا می‌خواهید ایده‌ای را مطرح کنید، می‌توانید یک Issue ایجاد کنید.

از اینکه برای بهتر شدن **Config Doctor** وقت می‌گذارید، سپاسگزاریم!

**هر مشارکتی ارزشمند است.**

---

<div align="center">

**Config Doctor — Built with care by Mpyj**

</div>