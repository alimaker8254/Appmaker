# Football App

اپلیکیشن فوتبالی واکنش‌گرا با React، TypeScript، Vite و Tailwind-ready architecture.

## امکانات نسخه اولیه
- صفحه اصلی و کارت مسابقات
- فهرست لیگ‌ها و تیم‌ها
- صفحه تاکتیک با چیدمان قابل تغییر
- صفحه آمار نمونه
- پوسته تاریک و روشن
- رابط فارسی و راست‌چین
- آماده انتشار با GitHub Pages

> داده‌های مسابقات و آمار فعلاً نمایشی هستند و هنوز به API زنده متصل نشده‌اند.

## اجرا
```bash
npm install
npm run dev
```

## ساخت
```bash
npm run build
```

## انتشار
Workflow موجود در `.github/workflows/deploy.yml` با هر push به شاخه `main` برنامه را build و به GitHub Pages منتشر می‌کند. در تنظیمات مخزن، بخش Pages را روی **GitHub Actions** قرار دهید.


## ساخت APK بازی Matchday Eleven با GitHub Actions

این مخزن علاوه بر اپلیکیشن وب، یک Workflow مستقل برای ساخت نسخه Android بازی Unity دارد:
`.github/workflows/unity-android.yml`

Workflow سورس عمومی بازی را از `mdmuntakim/pitch-unity` در مسیر موقت `pitch-unity/` دریافت می‌کند، تست‌های موتور را اجرا می‌کند و APK معماری arm64 را می‌سازد. سورس بازی با فایل‌های اپلیکیشن وب ادغام یا جایگزین نمی‌شود.

### تنظیم لایسنس Unity (یک‌بار)

در مسیر **Settings → Secrets and variables → Actions → New repository secret** یکی از این دو روش را تنظیم کنید:

- `UNITY_LICENSE`: محتوای فایل معتبر Unity `.ulf`، به‌صورت XML خام یا Base64؛ یا
- هر سه Secret زیر برای لایسنس سریال‌فعال‌شده:
  - `UNITY_EMAIL`
  - `UNITY_PASSWORD`
  - `UNITY_SERIAL`

لایسنس باید مجوز Unity Editor و Android/headless build را داشته باشد. بدون آن، Workflow عمداً پیش از شروع Build متوقف می‌شود و APK ساختگی تولید نمی‌کند. هیچ رمز یا فایل لایسنسی را در کد مخزن قرار ندهید.

### اجرای ساخت

- با هر `push` به شاخه `main`، ساخت خودکار اجرا می‌شود.
- برای اجرای دستی: **Actions → Build Matchday Eleven Android APK → Run workflow**.
- پس از موفقیت، از بخش **Artifacts** فایل `MatchdayEleven-arm64-apk` را دریافت کنید.
- گزارش‌های خطا در Artifact با نام `MatchdayEleven-build-logs` قرار می‌گیرند.

این Workflow خروجی APK را به‌عنوان Artifact نگه می‌دارد و به‌طور خودکار Release عمومی منتشر نمی‌کند.
