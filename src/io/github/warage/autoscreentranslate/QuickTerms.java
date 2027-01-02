// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Exact, short shopping labels that work even before installing models. */
final class QuickTerms {
    private static final Map<ReadingMode, Map<String, Map<ReadingMode, String>>> words =
            new EnumMap<>(ReadingMode.class);
    static {
        for (ReadingMode mode : ReadingMode.values()) words.put(mode, new HashMap<>());
        add("购物车", "カート", "Cart", "장바구니");
        add("加入购物车", "カートに入れる", "Add to cart", "장바구니 담기");
        add("立即购买", "今すぐ購入", "Buy now", "바로 구매");
        add("结算", "レジに進む", "Checkout", "결제하기");
        add("订单", "注文", "Orders", "주문");
        add("颜色", "カラー", "Color", "색상");
        add("尺码", "サイズ", "Size", "사이즈");
        add("数量", "数量", "Quantity", "수량");
        add("包邮", "送料無料", "Free shipping", "무료 배송");
        add("运费", "送料", "Shipping fee", "배송비");
        add("优惠券", "クーポン", "Coupon", "쿠폰");
        add("已售罄", "売り切れ", "Sold out", "품절");
        add("退款", "返金", "Refund", "환불");
        add("搜索", "検索", "Search", "검색");
        add("取消", "キャンセル", "Cancel", "취소");
    }
    private static void add(String zh, String ja, String en, String ko) {
        Map<ReadingMode,String> row = new EnumMap<>(ReadingMode.class);
        row.put(ReadingMode.CHINESE, zh);
        row.put(ReadingMode.JAPANESE, ja);
        row.put(ReadingMode.ENGLISH, en);
        row.put(ReadingMode.KOREAN, ko);
        for (ReadingMode mode : ReadingMode.values())
            words.get(mode).put(key(row.get(mode)), row);
    }
    private static String key(String s) {
        return s.trim().replace(" ", "").replace("　", "").toLowerCase(Locale.ROOT);
    }
    static String lookup(ReadingMode source, ReadingMode target, String text) {
        if (text.length() > 40 || source == target) return null;
        Map<ReadingMode,String> row = words.get(source).get(key(text));
        return row == null ? null : row.get(target);
    }
}
