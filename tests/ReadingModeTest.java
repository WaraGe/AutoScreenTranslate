// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

public final class ReadingModeTest {
    public static void main(String[] args) {
        assert ReadingMode.from(null) == ReadingMode.CHINESE;
        assert ReadingMode.from("invalid") == ReadingMode.CHINESE;
        for (ReadingMode mode : ReadingMode.values()) {
            assert ReadingMode.from(mode.code) == mode;
            assert !mode.accepts("1234 ・ …  ！");
            assert mode.accepts("한국어") == (mode == ReadingMode.KOREAN);
            assert ReadingMode.target(null, mode) != mode;
            assert ReadingMode.target(mode.code, mode) != mode;
            String[] cart = {"购物车", "カート", "Cart", "장바구니"};
            for (ReadingMode dest : ReadingMode.values()) {
                if (mode == dest) continue;
                assert ReadingMode.target(dest.code, mode) == dest;
                assert cart[dest.ordinal()].equals(QuickTerms.lookup(mode, dest, cart[mode.ordinal()]));
                assert QuickTerms.lookup(mode, dest, cart[mode.ordinal()] + " 123") == null;
            }
        }
        ReadingMode ja = ReadingMode.from("ja"), en = ReadingMode.from("en");
        assert ja.accepts("本日") && ja.accepts("ねえ") && ja.accepts("ネコ") && ja.accepts("ﾈｺ");
        assert !ja.accepts("OK") && !en.accepts("本日");
        assert en.accepts("Play") && !ReadingMode.CHINESE.accepts("ねえ");
        assert "ありがとう".equals(ja.paragraph("あり\r\nがとう"));
        assert "New game".equals(en.paragraph("New\ngame"));
        assert ReadingMode.target("bad", ReadingMode.JAPANESE) == ReadingMode.KOREAN;
        assert "Cart".equals(QuickTerms.lookup(ReadingMode.KOREAN, ReadingMode.ENGLISH, "장바구니"));
        System.out.println("Reading modes passed");
        System.out.println("12 translation directions passed");
    }
}
