# مصادر الملاحة المحلية

- MapLibre Native Android API: https://maplibre.org/maplibre-native/android/api/
  - يوفر واجهة Android لعرض الخرائط وواجهات offline ضمن الحزمة `org.maplibre.android`.
- MapLibre Android getting started: https://maplibre.org/maplibre-native/android/examples/getting-started/
  - مثال إضافة dependency هو `org.maplibre.gl:android-sdk:<version>`، وتذكر الصفحة الإصدار 11.8.0 كمثال.
- GraphHopper Open Source: https://www.graphhopper.com/open-source/
  - محرك Java للتوجيه يدعم بيانات OpenStreetMap ويذكر إمكانية النشر على الأجهزة المحمولة والعمل دون اتصال.
- Valhalla Route API: https://valhalla.github.io/valhalla/api/route/overview/
  - نتائج المسار تتضمن shape للمسار ومناورات وتعليمات نصية وتنبيهات لفظية تصلح للإرشاد الصوتي.
- BRouter offline routing: https://zod.github.io/brouter/features/offline.html
  - موجه Android يعمل دون اتصال، لكن جودة/زمن الحساب يتأثران بحجم المسافة وموارد الهاتف.
- Geofabrik Tunisia: https://download.geofabrik.de/africa/tunisia.html
  - ملف `tunisia-latest.osm.pbf` بحجم منشور يقارب 81.2 MB.
  - حزمة البلاطات المتجهية `tunisia-shortbread-1.0.mbtiles` بحجم منشور يقارب 89.3 MB.
  - البيانات من OpenStreetMap وتخضع لترخيص ODbL، ويجب إبقاء الإسناد داخل التطبيق.
