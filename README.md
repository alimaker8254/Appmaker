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
