# A&A — مدیریت کاربران

## ساختار و قراردادهای موجود

- شاخهٔ پیاده‌سازی: `a&a`، مقصد PR: `main` در همین ریپو.
- بک‌اند فعلی یک پروژهٔ multi-module Maven با Java 17 و Spring Boot است. A&A به‌عنوان لایهٔ مدیریت کاربران روی domain و persistence موجود سوار می‌شود؛ سرویس‌های جست‌وجو، نقش و DTOهای کاربر از همین بک‌اند استفاده می‌شوند.
- API BFF جست‌وجو: `POST /aa/api/users/search?page=&size=&sortBy=&asc=` با بدنهٔ آرایه‌ای از معیارهای فیلتر و پاسخ `SearchResult(items,total,page,size)`.
- API جزئیات: `GET /aa/api/users/{id}`.
- DTO موجود فقط شامل `id`, `username`, `email`, `status`, `active` است. UI فیلدهای ساختگی مانند نام کامل، نقش، تلفن، آخرین ورود یا آواتار واقعی اضافه نمی‌کند.
- API فعالیت کاربر `GET /api/users/{id}/activity` صفحه‌بندی سمت سرور ندارد؛ بنابراین جدول فعالیت با صفحه‌بندی سمت مرورگر ساخته نشده است.

## فرانت Angular

- سورس Angular 20 در `trusted-taxpayers-ui/` قرار دارد و رابط فارسی RTL، نمای جدولی/کارتی، جست‌وجو، فیلتر وضعیت، صفحه‌بندی سمت سرور و جزئیات فقط‌خواندنی را ارائه می‌کند.
- `UserApiService` فقط از BFFهای موجود `/aa/api/csrf`, `/aa/api/users/search` و `/aa/api/users/{id}` استفاده می‌کند.
- Angular از XSRF پیش‌فرض خود با cookie برابر `XSRF-TOKEN` و header برابر `X-XSRF-TOKEN` استفاده می‌کند.
- `npm test` تست قرارداد درخواست صفحه‌بندی‌شده و دریافت CSRF را اجرا می‌کند.
- `npm run build` خروجی production را می‌سازد و با `scripts/copy-to-spring.js` در `trusted-taxpayers-rs/src/main/resources/static/aa/` کپی می‌کند.
- `AaPanelController` مسیر `GET /aa/` را به `/aa/index.html` forward می‌کند. مسیر صفحه و فایل‌های Angular زیر همان زنجیرهٔ امنیتی مرورگر قرار دارند. فایل خطای امن `/aa/error.html` در public assets فرانت نگهداری می‌شود.

## Build و Compose

- GitHub Actions ابتدا Node.js 20 را نصب می‌کند، `npm install`, `npm test` و `npm run build` را اجرا می‌کند؛ سپس تست‌های امنیتی A&A و `mvn clean verify` را اجرا می‌کند.
- workflow بررسی می‌کند `index.html`, فایل bundle جاوااسکریپت و `error.html` واقعاً داخل JAR اجرایی Spring Boot بسته‌بندی شده باشند.
- `Dockerfile.backend` دو مرحلهٔ build دارد: Angular با Node 20 و سپس Maven/Spring Boot؛ خروجی Angular قبل از ساخت JAR در static resources قرار می‌گیرد.
- Compose سرویس frontend مجزا ندارد؛ سرویس backend خروجی Angular را روی همان origin سرو می‌کند. پورت عمومی پیش‌فرض `80` به پورت داخلی Spring Boot یعنی `8080` متصل است.
- پروفایل Compose باید `prod,aa-oidc` باشد تا هم تنظیمات production و هم زنجیرهٔ ورود مرورگری A&A فعال باشند.
- متغیرهای `APP_PUBLIC_BASE_URL`، `MAIL_HOST`، `MAIL_USERNAME` و `MAIL_PASSWORD` برای پیکربندی production الزامی هستند. مقادیر محرمانه باید فقط از secret store یا فایل محیط امن تأمین شوند.
- برای WSO2، `OAUTH2_ISSUER_URI`, `OAUTH2_CLIENT_ID`, `OAUTH2_CLIENT_SECRET` و در صورت نیاز `OAUTH2_JWK_SET_URI` از محیط دریافت می‌شوند. redirect URI ثبت‌شده در WSO2 باید دقیقاً `{baseUrl}/login/oauth2/code/tsp-client` باشد و با origin واقعی مرورگر مطابقت کند.

## ورود و امنیت

- ورود مرورگری از `oauth2Login` استاندارد Spring Security و profile اختیاری `aa-oidc` استفاده می‌کند؛ فرم دریافت رمز عبور سفارشی وجود ندارد.
- مسیرهای `/aa/**`, `/oauth2/**`, `/login/oauth2/**` و `/logout` از نشست مرورگر استفاده می‌کنند.
- `AaUserBffController` فقط جست‌وجو و جزئیات فقط‌خواندنی را ارائه می‌کند و `@PreAuthorize("hasAuthority('ADMIN')")` را حفظ می‌کند.
- APIهای موجود `/api/users/**` و `/api/v1/users/**` در زنجیرهٔ جداگانهٔ `STATELESS` باقی می‌مانند و فقط Bearer JWT را می‌پذیرند؛ نشست OIDC جایگزین Bearer JWT نمی‌شود.
- claim نقش با `OAUTH2_ROLES_CLAIM` (پیش‌فرض `roles`) تعیین می‌شود. فقط `ADMIN` یا `ROLE_ADMIN` authority لازم را ایجاد می‌کند.
- CSRF برای مسیرهای مرورگر و BFF فعال است. APIهای stateless همچنان CSRF نشست ندارند.
- در محیط HTTPS مقدار `AA_SESSION_COOKIE_SECURE=true) باشد. برای HTTP محلی فقط با آگاهی و به‌صورت موقت می‌توان آن را false کرد.

## وضعیت آزمون

- تست‌های Angular، build production، تست‌های امنیتی Spring و `mvn clean verify` باید روی آخرین commit PR سبز باشند.
- تست‌های Mock می‌توانند رفتار redirect و مجوزها را بررسی کنند؛ جایگزین تست واقعی discovery، authorization-code callback، role claims یا logout با WSO2 نیستند.
- اتصال واقعی WSO2 تا آماده‌شدن محیط آزمایشی در وضعیت «در انتظار محیط آزمایشی» باقی می‌ماند و شرط Merge نیست.

## مرز دامنه و داده

- این شاخه همان بک‌اند چندماژولی موجود را حفظ می‌کند؛ A&A از مدل کاربر و persistence موجود استفاده می‌کند.
- حذف wholesale ماژول‌های `trusted-taxpayers-*` بدون استخراج وابستگی‌های کاربر/نقش و طراحی مهاجرت schema، باعث شکستن BFF و persistence می‌شود. در این PR فقط پنل دستی جایگزین و سرویس frontend تکراری Compose حذف شده‌اند؛ هیچ دیتابیس یا migration عملیاتی تغییر نکرده است.
