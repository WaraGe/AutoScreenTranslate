// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** The persisted language code controls both OCR and the source translation model. */
enum ReadingMode {
    CHINESE("zh", "중국어"), JAPANESE("ja", "일본어"), ENGLISH("en", "영어"), KOREAN("ko", "한국어");

    final String code, title;
    ReadingMode(String code, String title) { this.code = code; this.title = title; }

    static ReadingMode from(String code) {
        for (ReadingMode mode : values()) if (mode.code.equals(code)) return mode;
        return CHINESE;
    }

    static ReadingMode target(String code, ReadingMode source) {
        for (ReadingMode mode : values()) if (mode != source && mode.code.equals(code)) return mode;
        return source == KOREAN ? ENGLISH : KOREAN;
    }

    String badge() {
        switch (this) {
            case JAPANESE: return "日";
            case ENGLISH: return "EN";
            case KOREAN: return "한";
            default: return "译";
        }
    }

    boolean accepts(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (this == KOREAN) {
                if ((c >= 0xac00 && c <= 0xd7a3) || (c >= 0x3131 && c <= 0x318e)
                        || (c >= 0x1100 && c <= 0x11ff)) return true;
            } else if (this == ENGLISH) {
                if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return true;
            } else {
                if (c >= 0x4e00 && c <= 0x9fff) return true;
                if (this == JAPANESE && ((c >= 0x3041 && c <= 0x3096)
                        || (c >= 0x30a1 && c <= 0x30fa) || (c >= 0xff66 && c <= 0xff9d))) return true;
            }
        }
        return false;
    }

    String paragraph(String raw) {
        return raw.replace("\r", "").replace("\n", this == JAPANESE ? "" : " ").trim();
    }
}
