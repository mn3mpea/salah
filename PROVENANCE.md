# من أين جاءت البيانات في التطبيق

هذا الملف يوثّق مصدر كل نص أو صورة أو صوت داخل التطبيق، والترخيص الذي يغطيه.
تاريخ التسجيل: ٢٤ ديسمبر ٢٠٢٦.

## صفحات المصحف (نص، مش صور)

- التطبيق بيعرض نص المصحف مقسوم على صفحات المصحف المدني (١ إلى ٦٠٤) باستخدام فهرس الصفحات الرسمي من تنزيل:
  https://tanzil.net/res/text/metadata/quran-data.js (برخصة CC BY 3.0)، والمحفوظ في `assets/quran/pages.txt`.
- صور صفحات المصحف اتشالت من التطبيق في الإصدار 3.8 بناء على طلبه (عايز القرآن كتابة مش صورة).
  الصور القديمة كانت من QuranHub/quran-pages-images (KFGQPC، رخصة The Unlicense) ولسه موجودة في تاريخ الريبو.
- خط المصحف: Amiri Quran (AmiriQuran-Regular.ttf) من مشروع Amiri، رخصة SIL Open Font License 1.1،
  محفوظ في `assets/fonts/` ومستخدم في شاشة القراءة بدل خط الجهاز. https://github.com/aliftype/amiri
- التحقق من النص (٢٥ ديسمبر ٢٠٢٦): ١١٤ ملف سورة، مجموع الآيات ٦٢٣٦، وعدد آيات كل سورة مطابق
  لجدول تنزيل الرسمي (QuranData.Sura) سورة بسورة، بدون أي فرق.

## نص القرآن

- مشروع تنزيل (Tanzil Project)، نص عثماني، برخصة Creative Commons Attribution 3.0. https://tanzil.net/docs/text_license
- فهرس الصفحات (٦٠٤ بداية صفحة): https://tanzil.net/res/text/metadata/quran-data.js بنفس الرخصة.

## ضبط التجويد

- بيانات quran-ws/quran-tajweed، الإصدار v0.5.0، برخصة Creative Commons Attribution 4.0.
  https://api.github.com/repos/quran-ws/quran-tajweed/tarball/v0.5.0

## تلاوة الآية آية (صوت)

- المصدر: `https://everyayah.com/data/<folder>/<SSS><AAA>.mp3`.
- الترخيص: **غير معلن**. الموقع لا ينشر صفحة شروط ولا ملف ترخيص للملفات الصوتية، ورابط الترخيص المذكور في ملف توقيتاته
  (`http://versebyversequran.com/site/license`) يرجع 404 اليوم. ملف `timings_files/000_disclaimer.txt` ينص على
  «(C) VerseByVerseQuran.com - You must link back to our site…» لكنه يخص ملفات التوقيت، ونحن لا نستخدمها.
- لذلك: حقوق التلاوات لأصحابها والمنتجين، والتطبيق يبثّها من الموقع ولا يحزمها، ويذكر المصدر في شاشة «المصادر والتراخيص».
  هذا إقرار بالوضع لا ادّعاء إذن. إن توفر مصدر بترخيص صريح، يُستبدل به.

## تلاوة السور

- mp3quran.net، بث وتنزيل عند الطلب، غير محزومة في التطبيق.

## التفسير

- يُجلب وقت الحاجة من Quran.com API، ولا يُحزم في التطبيق. Quran data provided by Quran Foundation.

## الأذكار

- open-azkar (github.com/ModatherAli/open-azkar) من حصن المسلم، برخصة CC0 1.0.

## تحديث التطبيق

- المانيفست (`version.json`: versionCode، versionName، size) وملف الـ APK يُقرآن أولًا من موقع صاحب التطبيق:
  `https://apps.mn3m.workers.dev/salah/version.json` و`https://apps.mn3m.workers.dev/salah/app.apk`.
- المانيفست على الموقع مولّد من `version.json` المرفق مع كل إصدار على جيت هَب، مش مكتوب بإيد.
- الاحتياطي لو الموقع ما ردّش: صفحة الإصدارات على جيت هَب (`releases/latest/download/...`) ثم `api.github.com`.
- التطبيق بياخد أعلى رقم نسخة من المصادر اللي ردّت، فلو واحد منهم متأخر ميفوّتش التحديث.
- مفيش أي بيانات عن المستخدم بتتبعت مع الطلب؛ الطلب بيروح من غير هيدرات تعريف.

## ما ليس في التطبيق

- لا نصوص ولا صور ولا أصوات مأخوذة من أي تطبيق آخر (بما فيها تطبيق Ayah). الميزات مبنية من مصادر مفتوحة كما هو موضح أعلاه.
