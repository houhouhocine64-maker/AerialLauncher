# Aerial Launcher

[English](#english) · [العربية](#العربية)

---

## English

A lightweight **home screen (launcher) for Android TV boxes** that plays aerial-style videos as a live background, with a clean glass-style app row, optional calm music, and a settings panel in English, French and Arabic.

> **This project ships no videos and no music.** You add your own files. Apple's aerial videos belong to Apple; the project is not affiliated with Apple or with the *Aerial Views* app.

### Features
- Looping video background (muted, capped at 1080p, broken files are skipped automatically)
- Smooth fade between videos, adjustable change interval, background brightness
- Round "glass" app icons, app name on focus, icons spin once on focus
- Endless (looping) app row with a **+** button to show/hide apps, move or hide apps with a long press
- Clock + date (system 12/24h, date in the chosen language), Wi-Fi indicator, shortcut to Android system settings
- Optional calm music (automatic or manual start, volume, next track)
- Languages: Arabic, French, English (or follow the system language)
- Export / import your settings to a file that survives re-installation

### Install (no computer needed)
1. Download `AerialLauncher.apk` from the **[Releases](../../releases)** page.
2. Install it on the TV box with any of these:
   - **Downloader** app (from the TV store): enter the APK link.
   - **USB drive**: copy the APK, open it with a file manager app on the TV.
   - **adb**: `adb connect <TV-IP>:5555` then `adb install -r AerialLauncher.apk`
3. If asked, allow the app you used (Downloader / file manager) to **install unknown apps** (TV Settings → Security).

### Grant file access (required to read your videos)
On first launch a dialog asks for **file access**. Press **Grant access** and enable the switch on the screen that opens. You can do it later from **Settings → File access**.
If your TV has no such screen, use adb once:
```
adb shell appops set com.example.aeriallauncher MANAGE_EXTERNAL_STORAGE allow
adb shell pm grant com.example.aeriallauncher android.permission.READ_EXTERNAL_STORAGE
```
(the second command may print an error on newer Android versions — ignore it).

### Add your videos and music
Create a folder named **`Aerial`** at the root of the TV's internal storage (`/sdcard/Aerial`) or of a USB drive, and copy files into it:

| What | Where | Formats |
|---|---|---|
| Videos | `Aerial/` | mp4, mov, mkv, webm |
| Music | `Aerial/Music/` (or `Aerial/`) | mp3, m4a, aac, ogg, opus, flac, wav |

Tips:
- Prefer **1080p** files; weak boxes struggle with 2K/4K or heavy HEVC. Use royalty-free music only.
- Format USB drives as **exFAT** or **FAT32** and verify that files copied correctly (a corrupted copy shows as a repeating or black background).
- With adb: `adb push *.mov /sdcard/Aerial/`
- The launcher also reads the app-private folder `Android/data/com.example.aeriallauncher/files/aerial/` (no permission needed).

### Use it
- **Up** from the app row → the two gears (left: Android system settings, right: launcher settings). **Menu** key also opens launcher settings.
- **Long-press OK** on an app → move left / move right / hide.
- **+** at the end of the row → choose which apps are visible.
- Settings: background change time, fade, brightness, music mode (auto/manual), play/stop music, volume, auto-hide the bar, clock position, language, file access, reset order, skip video, export/import settings.
- Exported settings are saved to `/sdcard/Aerial/launcher-settings.json`.

### Make it the home screen
Press **Home** and choose *Aerial Launcher* if your device asks which home app to use. Some Google TV devices do not offer this choice; the launcher still works from the apps list.

### Build from source
Push the project to GitHub: the workflow in `.github/workflows/build.yml` builds the APK (Actions → Artifacts). To publish a downloadable release:
```
git tag v1.0
git push origin v1.0
```
Or locally: Android SDK + JDK 17 + Gradle 8.9 → `gradle assembleDebug`.

> The APK is signed with a **public debug key** stored in this repository (`app/debug.keystore`) so that updates install over each other. Do not treat the signature as proof of origin; use your own key for serious distribution.

### Troubleshooting
- **Black background**: no videos found in `Aerial`, or file access not granted (Settings → File access).
- **Same video keeps repeating**: the other files are corrupted or unsupported; re-copy them and compare sizes.
- **Installation refused with "signatures do not match"**: uninstall the old copy once, then install.

### License and credits
MIT License (see `LICENSE`). Uses AndroidX Media3 / ExoPlayer and AndroidX RecyclerView (Apache License 2.0). Icons are drawn after Google's Material Design icons (Apache License 2.0).

---

<div dir="rtl" align="right">

## العربية

**شاشة رئيسية (لانشر) خفيفة لصناديق أندرويد تي في**، تعرض فيديوهات جوية كخلفية حيّة، مع شريط تطبيقات زجاجي أنيق، وموسيقى هادئة اختيارية، ولوحة إعدادات بالعربية والفرنسية والإنجليزية.

> **المشروع لا يتضمن أي فيديو أو موسيقى**، فأنت تضيف ملفاتك بنفسك. فيديوهات أبل الجوية ملك لأبل، والمشروع غير تابع لأبل ولا لتطبيق *Aerial Views*.

### المزايا
- خلفية فيديو متكررة (بدون صوت، بحد أقصى 1080p، ويتخطى الملفات التالفة تلقائياً)
- انتقال ناعم بين الفيديوهات، ومدة تغيير قابلة للضبط، وتحكم في سطوع الخلفية
- أيقونات دائرية زجاجية، واسم التطبيق يظهر عند التحديد، وتدور الأيقونة دورة واحدة
- شريط تطبيقات دوّار مع زر **+** لإظهار التطبيقات وإخفائها، ونقل أو إخفاء تطبيق بضغطة مطوّلة
- ساعة وتاريخ (نظام 12/24 حسب النظام، والتاريخ بلغة اللانشر)، ومؤشر Wi‑Fi، واختصار لإعدادات النظام
- موسيقى هادئة اختيارية (تشغيل تلقائي أو يدوي، ومستوى الصوت، والأغنية التالية)
- اللغات: العربية والفرنسية والإنجليزية (أو لغة النظام)
- تصدير الإعدادات واستيرادها من ملف يبقى بعد إعادة التثبيت

### التثبيت (بدون حاسوب)
1. نزّل `AerialLauncher.apk` من صفحة **[Releases](../../releases)**.
2. ثبّته على الصندوق بإحدى الطرق:
   - تطبيق **Downloader** (من متجر التلفاز): أدخل رابط ملف APK.
   - **فلاشة USB**: انسخ الملف إليها وافتحه بتطبيق إدارة ملفات على التلفاز.
   - **adb**: `adb connect <عنوان-التلفاز>:5555` ثم `adb install -r AerialLauncher.apk`
3. إن طُلب منك ذلك، اسمح للتطبيق الذي استعملته (Downloader أو مدير الملفات) بـ **تثبيت التطبيقات من مصادر غير معروفة** (إعدادات التلفاز ← الأمان).

### منح صلاحية الملفات (ضرورية لقراءة الفيديوهات)
عند أول تشغيل تظهر نافذة تطلب **صلاحية الوصول إلى الملفات**. اضغط **منح الصلاحية** وفعّل المفتاح في الشاشة التي تفتح. ويمكنك ذلك لاحقاً من **الإعدادات ← صلاحية الملفات**.
إن لم تتوفر هذه الشاشة في تلفازك فاستعمل adb مرة واحدة:
```
adb shell appops set com.example.aeriallauncher MANAGE_EXTERNAL_STORAGE allow
adb shell pm grant com.example.aeriallauncher android.permission.READ_EXTERNAL_STORAGE
```
(الأمر الثاني قد يعرض خطأ في إصدارات أندرويد الحديثة، فتجاهله.)

### إضافة الفيديوهات والموسيقى
أنشئ مجلداً اسمه **`Aerial`** في جذر التخزين الداخلي للتلفاز (`/sdcard/Aerial`) أو في جذر فلاشة USB، وانسخ الملفات إليه:

| النوع | المكان | الصيغ |
|---|---|---|
| فيديو | `Aerial/` | mp4 وmov وmkv وwebm |
| موسيقى | `Aerial/Music/` (أو `Aerial/`) | mp3 وm4a وaac وogg وopus وflac وwav |

نصائح:
- فضّل ملفات **1080p**، فالأجهزة الضعيفة تتعثر مع 2K/4K وملفات HEVC الثقيلة. واستعمل موسيقى مجانية الحقوق فقط.
- هيّئ الفلاشة بصيغة **exFAT** أو **FAT32**، وتأكد أن الملفات نُسخت كاملة (النسخة التالفة تظهر كخلفية سوداء أو فيديو يتكرر).
- بـ adb: `adb push *.mov /sdcard/Aerial/`
- يقرأ اللانشر أيضاً مجلد التطبيق الخاص `Android/data/com.example.aeriallauncher/files/aerial/` (بدون صلاحية).

### الاستعمال
- زر **أعلى** من شريط التطبيقات ← الترسان (اليسار: إعدادات أندرويد، واليمين: إعدادات اللانشر). وزر **Menu** يفتح إعدادات اللانشر أيضاً.
- **ضغطة مطوّلة على OK** فوق تطبيق ← نقل لليسار / نقل لليمين / إخفاء.
- زر **+** في آخر الشريط ← اختر التطبيقات الظاهرة.
- الإعدادات: مدة تغيير الخلفية، الانتقال الناعم، السطوع، وضع الموسيقى (تلقائي/يدوي)، تشغيل/إيقاف الموسيقى، مستوى الصوت، إخفاء الشريط تلقائياً، موضع الساعة، اللغة، صلاحية الملفات، إعادة الترتيب، تخطي الفيديو، تصدير/استيراد الإعدادات.
- تُحفظ الإعدادات المصدَّرة في `/sdcard/Aerial/launcher-settings.json`.

### جعله الشاشة الرئيسية
اضغط **Home** واختر *Aerial Launcher* إن سأل جهازك عن تطبيق الشاشة الرئيسية. بعض أجهزة Google TV لا تعرض هذا الخيار، لكن اللانشر يعمل من قائمة التطبيقات في كل الأحوال.

### البناء من المصدر
ارفع المشروع إلى GitHub، فيبني ملف `.github/workflows/build.yml` الـ APK (Actions ← Artifacts). ولنشر إصدار قابل للتنزيل:
```
git tag v1.0
git push origin v1.0
```
أو محلياً: Android SDK مع JDK 17 وGradle 8.9 ← `gradle assembleDebug`.

> يُوقَّع الـ APK بمفتاح **debug عام** محفوظ في المستودع (`app/debug.keystore`) ليتمكن التحديث من الحلول محل النسخة السابقة. فلا تعتبر التوقيع دليلاً على المصدر، واستعمل مفتاحك الخاص إن وزّعته على نطاق واسع.

### حل المشاكل
- **خلفية سوداء**: لا توجد فيديوهات في `Aerial`، أو لم تُمنح صلاحية الملفات (الإعدادات ← صلاحية الملفات).
- **نفس الفيديو يتكرر**: بقية الملفات تالفة أو غير مدعومة، فأعد نسخها وقارن الأحجام.
- **رفض التثبيت بسبب "signatures do not match"**: احذف النسخة القديمة مرة واحدة ثم ثبّت.

### الترخيص والاعتمادات
ترخيص MIT (انظر `LICENSE`). يستعمل AndroidX Media3 / ExoPlayer وAndroidX RecyclerView (ترخيص Apache 2.0). والأيقونات مرسومة على غرار أيقونات Material Design من جوجل (ترخيص Apache 2.0).

</div>
