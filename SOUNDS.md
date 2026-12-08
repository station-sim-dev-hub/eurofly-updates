# الأصوات — المصدر والترخيص

## الوضع الحالي (نسخة 0.5.1)

- **62 ملف مؤثرات** في `src/assets/sounds` و**84 ملف جملة** في `src/assets/voice`.
- كلهم **تسجيلات حقيقية CC0** من Freesound، مونو 48 كيلو، ما عدا:
  - `footstep.ogg` — خطوة قصيرة مدمجة (لا يوجد لها تسجيل حقيقي بعد).
- تفاصيل كل ملف ومؤلفه في `src/assets/sounds/LICENSE.txt`، ومعاه جدول يربط اسم الملف في اللعبة
  باسم الملف الأصلي في الترخيص.
- لا يوجد أي ملف من لعبة Eurofly، ولا أي صوت مصنّع.

## الجديد في 0.5

- محركات: `engine_idle` (أرضي)، `engine_cruise` (طيران)، ولكل طيارة محركها
  `plane_narrow_engine` و`plane_wide_engine` و`plane_prop_engine`، و`plane_narrow_start`.
- طيارة: `engine_spool`، `engine_shutdown`، `wind_real`، `runway_roll`، `gear_motor`،
  `flaps_motor`، `brake`.
- مطار: `amb_crowd_terminal`، `conveyor_baggage`، `turnstile`، `tray_slide`،
  `scanner_xray`، `bag_zip`، `customs_zip`، `customs_rummage`، `customs_stamp`، `bin_drop`.
- لاسلكي: `radio_ptt` قبل كل جملة برج، و`radio_static` تحتها.
- جمل البرج (`voice_tower_*`) بتمرّ على `tools/radio_filter.sh` قبل ما تدخل اللعبة:
  highpass 320، lowpass 3000، ضغط، فبتطلع صوت لاسلكي.
- متجر: `coin`، `cash_register`.

## اللي لسه ناقص (بدائل حقيقية، مش مصنّعة)

- `reverse_thrust` — مفيش تسجيل مجاني، فخطوة العكس بتشغّل `brake.ogg`.
- `plane_wide_start` — نسخة مؤقتة من `plane_narrow_start` لحد ما يتسجل 777 حقيقي.
- `tray_slide` — صينية بتتحط، مش بتتزحلق على سير. أقرب حاجة حقيقية متاحة.
- `scanner_xray` — ماكينة سكانر مكتب حقيقية، مش جهاز أشعة مطار.

## قاعدة الصوت

كل ملف معناه حدث واحد بس. الطباعة للتذاكر، الختم للجوازات، النداء للبوابة،
الباب للأبواب، المحرك للمحرك، الهنغار للورشة. والكلام بيوطّي المحرك والخلفية وراه.

## كيف تُستبدل الأصوات

اللعبة تحمّل من `src/assets/sounds/<الاسم>.ogg` أولًا، ولو الملف غير موجود ترجع إلى `res/raw`.
جمل الشخصيات من `src/assets/voice/<الاسم>_<رقم>.ogg`، ولو مش موجودة تتكلم بصوت الجهاز.

## الشاشة

قائمة المطور تعرض سطرًا واحدًا: «المؤثرات الصوتية من Freesound بترخيص CC0».
