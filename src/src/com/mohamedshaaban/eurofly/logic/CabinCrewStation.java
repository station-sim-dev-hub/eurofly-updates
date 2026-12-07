package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/**
 * The cabin crew role: five steps of a flight, each with its own effect, in order.
 * Nothing here raises a voice: the difficult passenger is handled calmly and quietly.
 */
public final class CabinCrewStation implements Station {
    private int step = 0;

    public String name() { return "دور المضيف الجوي"; }

    public String rule() {
        return "قواعد المضيف: الاستقبال على الباب أولًا، ثم فحص الأحزمة قبل الإقلاع، ثم الخدمة، ثم تهدئة أي مسافر بهدوء، ثم إعلان الهبوط، ثم تفتيش المقصورة بعد النزول. الصوت يبقى هاديًا مهما حدث.";
    }

    private static final Task[][] STEPS = new Task[][] {
        { // 1. welcoming passengers at the door
            new Task("مسافر يصعد والطيارة واقفة، وبطاقة صعوده في يده.",
                new String[]{"تحيته وفحص بطاقة الصعود ثم توجيهه للمقعد",
                             "توجيهه للمقعد دون فحص البطاقة",
                             "طلب تذكرة ورقية منه"},
                0,
                "صحيح. التحية ثم فحص البطاقة ثم المقعد.",
                "لا. البطاقة تُفحص على الباب قبل التوجيه.",
                null, null, null, "chime_pa"),
            new Task("مسافر يصعد وهو يجر حقيبة كبيرة.",
                new String[]{"تحيته وتوجيهه لتسليم الحقيبة للطاقم الأرضي",
                             "تركه يدخل بها إلى المقصورة",
                             "منعه من الصعود"},
                0,
                "صحيح. الحقيبة الكبيرة تُسلَّم على الباب.",
                "لا. الحقيبة الكبيرة لا تدخل المقصورة، ولا يُمنع المسافر.",
                null, null, null, "chime_pa")
        },
        { // 2. seat belts before takeoff
            new Task("مسافر جالس ويرفض ربط حزام الأمان قبل الإقلاع.",
                new String[]{"شرح السبب بهدوء والبقاء معه حتى يربطه",
                             "تجاهله حتى تقلع الطيارة",
                             "إنزاله من الطيارة"},
                0,
                "صحيح. الشرح الهادي يكفي، والحزام شرط إقلاع.",
                "لا. لا إقلاع بحزام مفتوح، والحل بالكلام الهادي.",
                null, null, null, "seatbelt"),
            new Task("طفل بجانب النافذة وحزامه غير مربوط.",
                new String[]{"ربط حزام الطفل والتأكد منه بنفسك",
                             "ترك الأمر لوالديه",
                             "نقله إلى مقعد آخر"},
                0,
                "صحيح. الحزام يُفحص بالعين واليد.",
                "لا. حزام الطفل مسؤولية المضيف أيضًا.",
                null, null, null, "seatbelt")
        },
        { // 3. service
            new Task("مسافر يطلب قهوة ساخنة والطائرة تمر باضطراب خفيف.",
                new String[]{"تأجيل المشروب الساخن وتقديم ماء بارد الآن",
                             "تقديم القهوة الساخنة فورًا",
                             "رفض الطلب تمامًا"},
                0,
                "صحيح. الساخن يؤجل وقت الاضطراب.",
                "لا. الساخن خطر وقت الاضطراب، والماء حل فوري.",
                null, null, new String[]{"water_pour", "crew_trolley", null}, "crew_trolley"),
            new Task("صف كامل يطلب مشروبات في وقت واحد.",
                new String[]{"البدء من أول الصف بهدوء واحدًا واحدًا",
                             "خدمة من ينادي بصوت أعلى",
                             "تجاهل الصف"},
                0,
                "صحيح. الترتيب يمنع الفوضى.",
                "لا. الخدمة بالترتيب، لا بصوت أعلى.",
                null, null, new String[]{"water_pour", "crew_trolley", null}, "crew_trolley")
        },
        { // 4. a difficult passenger, handled quietly
            new Task("مسافر يرفع صوته ويطلب تغيير مقعده بعد إغلاق الأبواب.",
                new String[]{"تهدئته بهدوء والبحث عن مقعد بديل بعد الإقلاع",
                             "رفع الصوت معه",
                             "تجاهله حتى يهدأ وحده"},
                0,
                "صحيح. الهدوء أولًا، ثم حل بعد الإقلاع.",
                "لا. رفع الصوت أو تجاهله يزيد المشكلة.",
                null, null, null, null),
            new Task("مسافران يتحدثان بصوت عالٍ ويضايقان من حولهما.",
                new String[]{"الاقتراب بهدوء وطلب خفض الصوت",
                             "الصراخ عليهما",
                             "تجاهلهما"},
                0,
                "صحيح. طلب هادي يكفي عادة.",
                "لا. لا صراخ في المقصورة.",
                null, null, null, null)
        },
        { // 5. announcement before landing
            new Task("الطيارة تبدأ الهبوط. ما الإعلان الصحيح؟",
                new String[]{"ربط الأحزمة وإغلاق الطاولات ورفع المقاعد",
                             "بدء تقديم الطعام",
                             "فتح الأبواب استعدادًا للنزول"},
                0,
                "صحيح. هذا إعلان الهبوط.",
                "لا. لا طعام ولا أبواب قبل التوقف.",
                null, null, null, "chime_pa")
        },
        { // 6. cabin after landing
            new Task("نزل المسافرون. ما أول خطوة في المقصورة؟",
                new String[]{"تفتيش المقصورة وجمع المخلفات وتنظيفها",
                             "ترك كل شيء كما هو",
                             "فتح الأبواب كلها قبل النزول"},
                0,
                "صحيح. التفتيش والتنظيف أولًا.",
                "لا. لا تُترك المقصورة قبل التفتيش والتنظيف.",
                null, null, null, "cabin_clean")
        }
    };

    public Task next(Random random) {
        Task[] variants = STEPS[step % STEPS.length];
        Task t = variants[random.nextInt(variants.length)];
        step++;
        return t;
    }

    public int stepCount() { return STEPS.length; }

    public void reset() { step = 0; }
}
