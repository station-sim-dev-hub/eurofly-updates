package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

public final class BoardingStation implements Station {
    public String name() { return "تجهيز المسافرين"; }
    public String rule() {
        return "قاعدة التجهيز: كل مسافر لازم يكون معاه بطاقة صعود ورقم مقعد قبل ما يركب. كبار السن وأصحاب الاحتياجات ليهم أولوية في الطابور.";
    }
    private static final Task[] CASES = new Task[] {
        new Task("مسافر معاه بطاقة صعود ومقعد ١٢ ألف.",
            new String[]{"ركّبه", "اطبعله بطاقة صعود الأول", "ارفض السفر"}, 0,
            "صح. البطاقة والمقعد موجودين.",
            "لأ. كل حاجة معاه، يركب.",
            "gate_ok", "ui_error"),
        new Task("مسافر معاه تذكرة بس، مفيش بطاقة صعود.",
            new String[]{"اطبعله بطاقة صعود الأول", "ركّبه", "ارفض السفر"}, 0,
            "صح. مفيش ركوب من غير بطاقة صعود.",
            "لأ. لازم بطاقة صعود الأول.",
            "printer", "ui_error"),
        new Task("ست كبيرة في السن واقفة في الطابور.",
            new String[]{"قدّمها الأول", "خليها تستنى دورها", "ارفض"}, 0,
            "صح. كبار السن ليهم أولوية.",
            "لأ. الأولوية لكبار السن.",
            "footstep", "ui_error"),
        new Task("مسافر معاه بطاقة صعود بس من غير رقم مقعد.",
            new String[]{"حدّدله مقعد الأول", "ركّبه", "ارفض"}, 0,
            "صح. المقعد لازم يتحدد قبل الركوب.",
            "لأ. لازم رقم مقعد.",
            "printer", "ui_error"),
        new Task("مسافر معاه بطاقة صعود ومقعد، وبيسافر على كرسي متحرك.",
            new String[]{"رتّبله النزول بالكرسي المتحرك وقدّمه الأول", "ركّبه في أي مكان", "خليه يستنى"}, 0,
            "صح. أصحاب الاحتياجات ليهم أولوية وتجهيز خاص.",
            "لأ. لازم تقدّمه وتجهّز كرسي متحرك.",
            "footstep", "ui_error")
    };
    public Task next(Random random) { return CASES[random.nextInt(CASES.length)]; }
}
