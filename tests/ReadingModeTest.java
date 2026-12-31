// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

public final class ReadingModeTest {
    public static void main(String[] args) {
        assert ReadingMode.from(null) == ReadingMode.CHINESE;
        assert ReadingMode.from("invalid") == ReadingMode.CHINESE;
        for (ReadingMode mode : ReadingMode.values()) {
            assert ReadingMode.from(mode.code) == mode;
            assert !mode.accepts("1234 ・ …  ！ 한국어");
        }
        ReadingMode ja = ReadingMode.from("ja"), en = ReadingMode.from("en");
        assert ja.accepts("本日") && ja.accepts("ねえ") && ja.accepts("ネコ") && ja.accepts("ﾈｺ");
        assert !ja.accepts("OK") && !en.accepts("本日");
        assert en.accepts("Play") && !ReadingMode.CHINESE.accepts("ねえ");
        assert "ありがとう".equals(ja.paragraph("あり\r\nがとう"));
        assert "New game".equals(en.paragraph("New\ngame"));
        System.out.println("Reading modes passed");
    }
}
