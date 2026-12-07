package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/**
 * A passenger falls ill in flight: six calm steps, in order, each with its own effect.
 * No frightening sound and no raised voices anywhere in this scene.
 */
public final class MedicalStation implements Station {
    private int step = 0;

    public String name() { return "حالة طبية في الجو"; }

    public String rule() {
        return "قواعد الحالة الطبية: النداء أولًا، ثم الفحص، ثم الإسعافات الأولية، ثم الأكسجين، ثم الماء أو الدواء، ثم تطمين المسافرين وإبلاغ الكابتن. الصوت يبقى هاديًا.";
    }

    private static final Task[] STEPS = new Task[] {
        new Task("النداء: مسافر تعبان في المقعد رقم أربعتاشر.",
            new String[]{"التحرك بسرعة إليه ومعك شنطة الإسعاف",
                         "الانتظار حتى ينادي مرة أخرى",
                         "إرسال مسافر آخر ليفحصه"},
            0,
            "صحيح. التحرك السريع أول خطوة.",
            "لا. لا انتظار في حالة طبية، والفحص عمل المضيف.",
            null, null, null, "aisle_run"),
        new Task("المسافر شاحب ويقول إنه تعبان وكحته شديدة.",
            new String[]{"سؤاله عن الأعراض وفحص تنفسه ونبضه",
                         "إعطاؤه دواء على الفور",
                         "طلب الوقوف من مكانه"},
            0,
            "صحيح. الأعراض تُعرف قبل أي دواء.",
            "لا. لا دواء قبل الفحص، ولا وقوف لمريض.",
            null, null, null, "cough"),
        new Task("بدأ الإسعافات الأولية.",
            new String[]{"فتح شنطة الإسعاف ومساعدته على التنفس",
                         "صب ماء على وجهه",
                         "تركه وحده قليلًا"},
            0,
            "صحيح. الشنطة والتنفس أولًا.",
            "لا. لا ماء على الوجه ولا تركه وحده.",
            null, null, null, "first_aid_bag"),
        new Task("التنفس ما زال متعبًا.",
            new String[]{"تركيب قناع الأكسجين بهدوء",
                         "تأجيل الأكسجين حتى يهدأ",
                         "فتح النافذة"},
            0,
            "صحيح. الأكسجين في هذه الحالة.",
            "لا. الأكسجين لا يؤجل، والنافذة لا تُفتح.",
            null, null, null, "oxygen_mask"),
        new Task("المسافر تحسّن قليلًا وطلب ماء.",
            new String[]{"إعطاؤه ماء باردًا ببطء وسؤال إن كان طبيبًا بين المسافرين",
                         "إعطاؤه أي دواء متاح",
                         "منعه من الشرب"},
            0,
            "صحيح. الماء ببطء، والطبيب إن وُجد.",
            "لا. لا دواء من عندك، ولا منع للماء.",
            null, null, null, "water_pour"),
        new Task("الحالة استقرت. ما آخر خطوة؟",
            new String[]{"تطمين المسافرين بهدوء وإبلاغ الكابتن",
                         "إخفاء ما حدث عن الجميع",
                         "إعلان حالة طوارئ بصوت عالٍ"},
            0,
            "صحيح. طمأنة هادية وإبلاغ الكابتن.",
            "لا. لا إخفاء ولا رفع صوت.",
            null, null, null, "interphone")
    };

    public Task next(Random random) { Task t = STEPS[step % STEPS.length]; step++; return t; }
    public int stepCount() { return STEPS.length; }
    public void reset() { step = 0; }
}
