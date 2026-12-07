# MyLife

تطبيق أندرويد (Kotlin + Compose) + لوحة مسؤول ويب منفصلة (`admin/`) + Firebase + GitHub Actions.

```
app/                      تطبيق الأندرويد
admin/                    لوحة المسؤول (موقع ويب منفصل، يترفع على Firebase Hosting)
firebase/firestore.rules  قواعد الأمان
.github/workflows/        بناء APK وإصدار Release تلقائي
```

## الإعداد (مرة واحدة)

### 1) Firebase
1. https://console.firebase.google.com → Create project.
2. Build → Authentication → Sign-in method → فعّل **Email/Password**.
3. Build → Firestore Database → Create (production mode).
4. Project settings → Add app → **Android**، package: `com.mylife.app` → نزّل `google-services.json` وحطه في `app/`.
5. Project settings → Add app → **Web** → انسخ الإعدادات في `admin/firebase-config.js`.
6. نشر القواعد والإدارة:
   ```
   npm i -g firebase-tools && firebase login
   firebase use --add          # اختر المشروع
   firebase deploy --only firestore:rules,hosting
   ```
7. **أول مسؤول:** سجّل حساب من التطبيق، ثم من Firestore Console افتح `users/{uid}` وغيّر `role` إلى `admin`. (القواعد تمنع أي مستخدم من ترقية نفسه.)
   بعدها ادخل على رابط Hosting بنفس الحساب.

### 2) GitHub
1. أنشئ مستودع **Public** (مطلوب ليفحص التطبيق التحديثات بدون مفتاح) وارفع الكود.
2. في `app/build.gradle.kts` غيّر `OWNER/REPO` إلى `اسمك/اسم-المستودع`.
3. أنشئ مفتاح التوقيع (احتفظ به بأمان — ضياعه = لا تحديثات للمستخدمين الحاليين):
   ```
   keytool -genkeypair -v -keystore release.jks -alias mylife -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 release.jks
   ```
4. Settings → Secrets and variables → Actions، أضف:
   `GOOGLE_SERVICES_JSON` (base64 للملف)، `KEYSTORE_BASE64`، `KEYSTORE_PASSWORD`، `KEY_ALIAS`، `KEY_PASSWORD`.

### 3) إصدار تحديث
```
git tag v0.2.0 && git push origin v0.2.0
```
الـ Action يبني APK موقّع وينشره في Releases. التطبيق يفحص آخر Release عند الفتح ويعرض زر التنزيل.
(المستخدم لازم يسمح بـ "تثبيت تطبيقات غير معروفة" عند أول تثبيت من خارج Google Play.)
لإجبار المستخدمين على التحديث: لوحة المسؤول ← التحديثات ← الحد الأدنى للإصدار.

## دخول لوحة المسؤول (أسهل طريقة: GitHub Pages)
1. املأ `admin/firebase-config.js` (إعدادات تطبيق **Web** من Firebase) وارفعه. هذه القيم عامة وليست أسراراً، والحماية بقواعد Firestore.
2. GitHub ← Settings ← Pages ← Source: **GitHub Actions**. الـ workflow `admin-pages.yml` ينشر مجلد `admin/` تلقائياً.
3. الرابط يكون `https://USERNAME.github.io/REPO/`.
4. Firebase ← Authentication ← Settings ← Authorized domains ← Add domain: `USERNAME.github.io`.
5. افتح التطبيق وسجّل دخول، ثم Settings ← انسخ **UID**. من Firestore ← `users` ← المستند ← غيّر `role` إلى `admin`.
6. ادخل رابط لوحة المسؤول بنفس البريد وكلمة المرور.
(اختياري) ضع الرابط في `ADMIN_URL` داخل `app/build.gradle.kts` فيظهر زر "فتح لوحة المسؤول" للمسؤول فقط داخل الإعدادات.

## الخصوصية
- المسؤول يشوف الاسم والبريد والسن وحالة الحساب فقط، ويتحكم في التفعيل والساعة والتقويم والدعم.
- بيانات الصحة والملاحظات تحت `users/{uid}/...` ولو اتزامنت تبقى للمستخدم وحده (القواعد تمنع المسؤول).
- لا تحفظ كلمات المرور في التطبيق؛ Firebase Auth يتولاها.
- بيانات الصحة حساسة: جهّز سياسة خصوصية وشروط استخدام قبل النشر العام.

## الحالة
جاهز: الدخول والتسجيل، حالة الحساب (تفعيل/إيقاف/ساعة/تقويم)، فحص التحديثات، قفل بصمة/PIN، معلومات الطوارئ، نسخ احتياطي مشفر، لوحة المسؤول، CI.
شاشات (Room محلي): الرئيسية + التقويم، الملاحظات (مع ملاحظة صوتية بتفريغ نصي)، المهام، العمل (شهور + جدول + إضافة يدوية + تقييم + PDF)، القلب (نبض/ضغط/سكر + نصائح + تنفس)، مالية أساسية، الإعدادات (لغة/مظهر).
التالي: Health Connect للخطوات والنبض من الساعة، ميزانية ورسوم المالية، أهداف الصحة، ودجت Glance، ترجمة كل النصوص للإنجليزي، مزامنة اختيارية للسحابة.

> ملاحظة: الكود اتكتب بدون Android SDK ولم يُبنَ بعد. لو ظهر خطأ في Sync/Build ابعته للمساعد.
