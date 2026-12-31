// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shopping helpers (v0.1.1, toggleable): built-in Taobao glossary for short
 * UI words ML Kit often mangles, CNY->KRW price labels, and Chinese unit
 * conversion. All offline; the exchange rate is a user-set estimate.
 */
final class ShoppingTools {
    private static final Map<String, String> GLOSSARY = new HashMap<>();
    static {
        String[][] words = {
            {"加入购物车", "장바구니 담기"}, {"立即购买", "바로 구매"},
            {"领券购买", "쿠폰 받고 구매"}, {"优惠券", "쿠폰"}, {"领券", "쿠폰 받기"},
            {"包邮", "무료배송"}, {"运费", "배송비"}, {"快递", "택배"},
            {"发货", "발송"}, {"已发货", "발송됨"}, {"待发货", "발송 대기"},
            {"收货", "수령"}, {"确认收货", "수령 확인"}, {"退款", "환불"},
            {"退货", "반품"}, {"换货", "교환"}, {"七天无理由", "7일 이내 단순 변심 반품"},
            {"退货运费险", "반품 배송비 보험"}, {"客服", "고객센터"},
            {"联系客服", "판매자 문의"}, {"店铺", "상점"}, {"进店", "상점 들어가기"},
            {"收藏", "찜"}, {"已收藏", "찜함"}, {"关注", "팔로우"},
            {"评价", "리뷰"}, {"好评", "좋은 평가"}, {"差评", "나쁜 평가"},
            {"销量", "판매량"}, {"已售", "판매됨"}, {"库存", "재고"},
            {"现货", "재고 있음"}, {"预售", "예약판매"}, {"缺货", "품절"},
            {"红", "빨강"}, {"黑", "검정"}, {"白", "흰색"}, {"蓝", "파랑"},
            {"绿", "초록"}, {"灰", "회색"}, {"粉", "분홍"}, {"紫", "보라"},
            {"红色", "빨강"}, {"黑色", "검정"}, {"白色", "흰색"}, {"蓝色", "파랑"},
            {"绿色", "초록"}, {"灰色", "회색"}, {"粉色", "분홍"}, {"紫色", "보라"},
            {"金色", "금색"}, {"银色", "은색"}, {"深灰色", "진회색"}, {"浅灰色", "연회색"},
            {"颜色", "색상"}, {"尺码", "사이즈"}, {"规格", "옵션/규격"},
            {"数量", "수량"}, {"价格", "가격"}, {"原价", "정가"},
            {"活动价", "행사가"}, {"到手价", "실구매가"}, {"满减", "금액 할인"},
            {"折扣", "할인"}, {"秒杀", "타임세일"}, {"限时", "기간 한정"},
            {"新品", "신상품"}, {"热卖", "인기상품"}, {"推荐", "추천"},
            {"详情", "상세정보"}, {"参数", "스펙"}, {"材质", "소재"},
            {"品牌", "브랜드"}, {"产地", "원산지"}, {"正品", "정품"},
            {"假一赔十", "가품 시 10배 보상"}, {"官方", "공식"},
            {"旗舰店", "공식 플래그십 스토어"}, {"专卖店", "전문점"},
            {"购物车", "장바구니"}, {"结算", "결제하기"}, {"提交订单", "주문 제출"},
            {"付款", "결제"}, {"待付款", "결제 대기"}, {"订单", "주문"},
            {"我的订单", "내 주문"}, {"地址", "주소"}, {"收货地址", "배송지"},
            {"搜索", "검색"}, {"筛选", "필터"}, {"排序", "정렬"},
            {"综合", "종합순"}, {"价格从低到高", "가격 낮은순"},
            {"价格从高到低", "가격 높은순"}, {"销量优先", "판매량순"},
            {"好评优先", "평점순"}, {"免费", "무료"}, {"赠品", "사은품"},
            {"买一送一", "1+1"}, {"第二件半价", "두 번째 반값"},
            {"大号", "라지"}, {"中号", "미디엄"}, {"小号", "스몰"},
            {"均码", "프리사이즈"}, {"加厚", "두꺼운"}, {"加绒", "기모"},
            {"纯棉", "순면"}, {"防水", "방수"}, {"透气", "통기성"},
            {"轻便", "가벼움"}, {"耐用", "튼튼함"}, {"高品质", "고품질"},
            {"下单", "주문하기"}, {"催发货", "발송 재촉"}, {"物流", "배송 조회"},
            {"签收", "수령 완료"}, {"好评返现", "리뷰 캐시백"},
            {"晒单", "구매 인증"}, {"问大家", "구매자 Q&A"},
            {"宝贝", "상품"}, {"亲", "고객님"}, {"商家", "판매자"},
            {"平台", "플랫폼"}, {"保证金", "보증금"}, {"极速退款", "빠른 환불"},
        };
        String[][] electronics = {
            {"官方标配", "공식 기본 구성"}, {"标配", "기본 구성"}, {"套餐一", "세트 1"}, {"套餐二", "세트 2"},
            {"单机", "기기 단품"}, {"裸机", "본체만"}, {"仅主机", "본체만"}, {"不含笔", "펜 미포함"},
            {"含笔", "펜 포함"}, {"不含键盘", "키보드 미포함"}, {"含键盘", "키보드 포함"},
            {"原装充电器", "정품 충전기"}, {"充电套装", "충전 세트"}, {"保护套", "보호 케이스"},
            {"全新", "새 제품"}, {"全新未拆封", "새 제품 · 미개봉"}, {"未拆封", "미개봉"},
            {"已拆封", "개봉됨"}, {"未激活", "미활성화"}, {"已激活", "활성화됨"},
            {"二手", "중고"}, {"几乎全新", "새 제품에 가까운 상태"}, {"翻新机", "리퍼비시 제품"},
            {"官翻机", "공식 리퍼비시 제품"}, {"展示机", "전시 제품"}, {"样机", "시연 제품"},
            {"国行", "중국 내수 정식 유통판"}, {"国行正品", "중국 내수 정품"}, {"港版", "홍콩판"},
            {"国际版", "글로벌판"}, {"海外版", "해외판"}, {"中国版", "중국판"},
            {"店铺保修", "판매점 보증"}, {"全国联保", "중국 전국 공동 보증"}, {"保修期", "보증 기간"},
            {"不支持退换", "반품·교환 불가"}, {"不支持七天无理由退货", "7일 단순 변심 반품 불가"},
            {"支持七天无理由退货", "7일 단순 변심 반품 가능"}, {"不包邮", "배송비 별도"},
            {"定金", "예약금"}, {"尾款", "잔금"}, {"券后价", "쿠폰 적용가"}, {"补贴价", "보조금 적용가"},
            {"以旧换新", "보상 판매"}, {"仅退款", "반품 없이 환불"}, {"退货退款", "반품 후 환불"},
            {"处理器", "프로세서"}, {"运行内存", "RAM"}, {"存储容量", "저장 용량"}, {"刷新率", "주사율"},
            {"屏幕尺寸", "화면 크기"}, {"电池容量", "배터리 용량"}, {"触控笔", "스타일러스 펜"},
            {"手写笔", "필기용 펜"}, {"平板电脑", "태블릿"}, {"柔光版", "저반사 화면 버전"},
            {"标准版", "일반판"}, {"高配版", "고사양 버전"}, {"插卡版", "유심 지원 모델"},
            {"到货通知", "입고 알림"}, {"暂时缺货", "일시 품절"}, {"预计发货", "발송 예정"}
        };
        for (String[] w : electronics) GLOSSARY.put(w[0], w[1]);
        for (String[] w : words) GLOSSARY.put(w[0], w[1]);
    }

    private ShoppingTools() {}

    static final String CUSTOM = "personal_terms_v1";

    static Map<String,String> parseTerms(String lines) {
        Map<String,String> terms = new HashMap<>();
        int number = 0;
        for (String raw : lines.split("\\n")) {
            number++;
            String line = raw.trim();
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq < 1) throw new IllegalArgumentException(number + "번째 줄을 중국어=한국어 형식으로 입력하세요.");
            String key = normalizeKey(line.substring(0, eq));
            String value = line.substring(eq + 1).trim();
            if (key.isEmpty() || value.isEmpty() || key.length() > 80 || value.length() > 120)
                throw new IllegalArgumentException(number + "번째 줄의 원문(1~80자)과 번역(1~120자)을 확인하세요.");
            if (terms.put(key, value) != null)
                throw new IllegalArgumentException(number + "번째 줄에 중복된 원문이 있습니다.");
            if (terms.size() > 100) throw new IllegalArgumentException("최대 100개까지 저장할 수 있습니다.");
        }
        return terms;
    }

    static String normalizeKey(String s) {
        return s.trim().replace(" ", "").replace("\u3000", "").replace("\n", "").replace("\t", "");
    }

    static String translateTerm(String src, Map<String,String> personal) {
        String key = normalizeKey(src);
        String match = personal.get(key);
        return match == null ? GLOSSARY.get(key) : match;
    }

    /** Exact glossary hit for short UI text, or null. */
    static String glossary(String src) {
        String s = src.trim().replace(" ", "").replace("\u3000", "").replace("\n", "").replace("\t", "");
        return GLOSSARY.get(s);
    }

    private static final String PREFIX = "(?:[¥￥]|(?i:RMB|CNY)|人民币)";
    private static final String SUFFIX = "(?:元|(?i:RMB|CNY)|人民币|块钱)";
    private static final String NUMBER = "((?:[0-9]{1,3}(?:,[0-9]{3})++|[0-9]++)(?:\\.[0-9]{1,2})?)(?![0-9]|[.,][0-9])";
    private static final String AMOUNT = "(" + PREFIX + ")?\\s*" + NUMBER + "\\s*(万)?\\s*(" + SUFFIX + ")?";
    private static final String SEPARATOR = "[-~～–—至－−]";
    private static final Pattern RANGE = Pattern.compile("(?<![0-9.,])" + AMOUNT
            + "\\s*" + SEPARATOR + "\\s*" + AMOUNT + "(?![A-Za-z0-9])");
    private static final Pattern PRICE = Pattern.compile("(?<![0-9.,])" + AMOUNT);

    // If range parsing failed, don't quote just one endpoint as a fixed price.
    // normalize() limits each gap to a single space.
    private static final Pattern RANGE_LEFT = Pattern.compile("[0-9.,元万] ?" + SEPARATOR + " ?$");
    private static final Pattern RANGE_RIGHT = Pattern.compile(" ?" + SEPARATOR + " ?(?:" + PREFIX + " ?)?[0-9.,]");

    // The outer currency markers can apply to both endpoints. A marker
    // inside the range alone could instead belong to just one number.
    private static boolean currencyRange(Matcher range) {
        return range.group(1) != null || range.group(8) != null
                || (range.group(4) != null && range.group(5) != null);
    }

    // A standalone terminal 起 marks a lower bound. Never strip it from
    // 起送, 起拍 or other prose, or apply it to both ends of a range.
    private static boolean startingPrice(String text, Matcher amount) {
        int tail = amount.end();
        return text.endsWith("起") && (tail == text.length() - 1
                || (tail == text.length() - 2 && text.charAt(tail) == ' '));
    }

    private static double singleAmount(Matcher amount) {
        return parseNum(amount.group(2)) * (amount.group(3) != null ? 10000 : 1);
    }

    // Only a complete price or range (optionally preceded by an exact
    // shopping term) is safe to render without translating the whole line.
    // Empty caption means price alone. Null retains the ML path for prose.
    static String priceCaption(String src, Map<String,String> personal, boolean glossary) {
        if (src.length() > 96 || !looksLikePrice(src)) return null;
        String text = normalize(src).trim();
        Matcher m = PRICE.matcher(text);
        if (!m.find() || (m.end() != text.length() && !startingPrice(text, m))
                || (m.group(1) == null && m.group(4) == null) || !validAmount(singleAmount(m))) {
            m = RANGE.matcher(text);
            if (!m.find() || m.end() != text.length() || !currencyRange(m)
                    || !validAmount(rangeStart(m)) || !validAmount(rangeEnd(m))) return null;
        }
        if (m.start() == 0) return "";
        if (!glossary) return null;
        String key = text.substring(0, m.start()).trim();
        if (key.endsWith("：") || key.endsWith(":")) key = key.substring(0, key.length() - 1);
        return translateTerm(key, personal);
    }

    static boolean shortColor(String text) {
        String key = normalizeKey(text);
        return key.length() == 2 && key.charAt(1) == '色'
                && key.charAt(0) >= '\u4e00' && key.charAt(0) <= '\u9fff';
    }

    static boolean knownColor(String text) {
        return shortColor(text) && !"颜色".equals(normalizeKey(text)) && glossary(text) != null;
    }

    // Match whole options only. Do not split prose, identifiers or an OCR
    // line ending in a dangling "+" away from its continuation.
    private static final Pattern CAPACITY = Pattern.compile(
            "(?i)[1-9][0-9]{0,3}\\s*(?:GB?|TB?)(?:\\s*[+＋]\\s*[1-9][0-9]{0,3}\\s*(?:GB?|TB?))?");

    private static final String EXTENDED_SIZE = "(?:X{1,2}S|X{1,5}L|(?:[2-9]|10) ?XL)";
    private static final Pattern SIZE = Pattern.compile(EXTENDED_SIZE);
    private static final Pattern SIZE_WEIGHT = Pattern.compile(
            "(" + EXTENDED_SIZE + "|[SML]) ?([0-9].*斤)");

    private static String optionText(String line) {
        // Fold full-width unit letters for matching only. Keep the OCR text for display.
        StringBuilder value = new StringBuilder(normalize(line).trim());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ((c >= 'Ａ' && c <= 'Ｚ') || (c >= 'ａ' && c <= 'ｚ'))
                value.setCharAt(i, (char) (c - 'Ａ' + 'A'));
        }
        return value.toString();
    }

    static boolean specOption(String line) {
        if (line.length() > 48 || line.indexOf('\n') >= 0 || line.indexOf('\r') >= 0) return false;
        String option = optionText(line);
        return CAPACITY.matcher(option).matches() || ShopSettings.measureOption(option)
                || SIZE.matcher(option).matches();
    }

    // OCR can group several option buttons into one block. Never pick words
    // out of a sentence or split a wrapped full-block glossary override.
    static boolean splitOptions(String block, java.util.List<String> lines,
                                Map<String,String> personal, boolean convert, boolean glossary) {
        if (lines.size() < 2 || (glossary && translateTerm(block, personal) != null)) return false;
        boolean allColors = glossary, knownColorPresent = false, allRecognized = true;
        // Single letters are ambiguous outside a group of size choices.
        boolean allSizes = true;
        StringBuilder joined = new StringBuilder();
        for (String line : lines) {
            joined.append(line);
            allColors &= shortColor(line);
            knownColorPresent |= knownColor(line);
            boolean singleSize = line.length() == 1 && "SMLＳＭＬ".contains(line);
            if (allSizes && !singleSize)
                allSizes = line.length() <= 16 && SIZE.matcher(optionText(line)).matches();
            if (!specOption(line) && (!glossary || translateTerm(line, personal) == null)
                    && (!convert || (priceCaption(line, personal, glossary) == null
                            && unitOption(line) == null))) {
                allRecognized = false;
            }
        }
        return (allRecognized || allSizes || (allColors && knownColorPresent))
                && normalizeKey(block).equals(normalizeKey(joined.toString()));
    }

    private static String normalize(String src) {
        StringBuilder s = new StringBuilder(src.length());
        for (int i = 0; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c >= '０' && c <= '９') c = (char) ('0' + c - '０');
            if (c == '，' && i+1 < src.length() && Character.isDigit(src.charAt(i+1))) c = ',';
            if (c == '．') c = '.';
            // OCR may emit long runs of padding. Bound adjacent optional
            // whitespace matches without joining separate numbers.
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                if (s.length() > 0 && s.charAt(s.length() - 1) == ' ') continue;
                c = ' ';
            }
            s.append(c);
        }
        return s.toString();
    }

    private static double rangeStart(Matcher range) {
        double value = parseNum(range.group(2));
        boolean sharedWan = range.group(7) != null && range.group(4) == null
                && range.group(5) == null && value <= parseNum(range.group(6));
        return value * (range.group(3) != null || sharedWan ? 10000 : 1);
    }

    private static double rangeEnd(Matcher range) {
        return parseNum(range.group(6)) * (range.group(7) != null ? 10000 : 1);
    }

    private static boolean validAmount(double cny) {
        return cny > 0 && cny <= 10000000;
    }

    private static String won(double cny, float rate) {
        if (!validAmount(cny) || !(rate > 0 && rate < 100000)) return null;
        long value = Math.round(cny * rate / 10.0) * 10;
        return String.format(java.util.Locale.KOREA, "%,d", value);
    }

    static String priceLabel(String src, float rate) {
        if (src.length() > 1024 || !looksLikePrice(src)) return null;
        String text = normalize(src).trim();
        Matcher range = RANGE.matcher(text);
        while (range.find()) {
            if (!currencyRange(range)) continue;
            if (startingPrice(text, range)) return null;
            String a = won(rangeStart(range), rate);
            String b = won(rangeEnd(range), rate);
            if (a != null && b != null) return "≈" + a + "~" + b + "원";
        }
        Matcher m = PRICE.matcher(text);
        java.util.Set<String> values = new java.util.LinkedHashSet<>();
        while (m.find() && values.size() < 3) {
            if (m.group(1) == null && m.group(4) == null) continue;
            if (RANGE_LEFT.matcher(text).region(Math.max(0, m.start() - 4), m.start()).find()
                    || RANGE_RIGHT.matcher(text).region(m.end(), text.length()).lookingAt()) continue;
            String amount = won(singleAmount(m), rate);
            if (amount != null) values.add("≈" + amount + (startingPrice(text, m) ? "원부터" : "원"));
        }
        return values.isEmpty() ? null : String.join(" / ", values);
    }

    static boolean looksLikePrice(String src) {
        // Avoid scanning non-price OCR blocks with the full number parser.
        return CURRENCY.matcher(src).find() && DIGIT.matcher(src).find();
    }
    private static final Pattern DIGIT = Pattern.compile("[0-9０-９]");
    private static final Pattern CURRENCY = Pattern.compile(PREFIX + "|" + SUFFIX);

    // Chinese shopping units, longest first so 千克 wins over 克 and
    // 平方米/厘米/毫米 win over 米. Optional range: "1-2斤", "500~1000克".
    private static final String QUANTITY =
            "((?:[0-9]{1,3}(?:,[0-9]{3})++|[0-9]++)(?:\\.[0-9]++)?)(?![0-9]|[.,][0-9])";
    private static final String UNIT_NAME = "(千克|公斤|克|毫升|升|平方米|厘米|毫米|米|英寸|斤|两)";
    private static final Pattern UNIT = Pattern.compile(
            "(?<![0-9.,])" + QUANTITY + "(?:\\s*" + SEPARATOR + "\\s*" + QUANTITY + ")?"
            + "\\s*" + UNIT_NAME + "(?:\\s*(半)(?!价))?");
    private static final Pattern RANGE_SEPARATOR = Pattern.compile(SEPARATOR);
    private static final Pattern REPEATED_UNIT = Pattern.compile(
            "(?<![0-9.,])" + QUANTITY + "\\s*" + UNIT_NAME + "\\s*" + SEPARATOR
            + "\\s*" + QUANTITY + "\\s*\\2");

    // Only fold identical units (100斤至120斤 -> 100-120斤). Leave the
    // original text intact for display, personal terms and OCR verification.
    private static String quantityText(String src) {
        String text = normalize(src);
        if (!RANGE_SEPARATOR.matcher(text).find()) return text;
        return REPEATED_UNIT.matcher(text).replaceAll("$1-$3$2");
    }

    // Complete quantities and size charts need no translation model. Leave
    // mixed prose and partial OCR matches on the normal path.
    static String unitOption(String src) {
        if (src.length() > 96) return null;
        String text = quantityText(src).trim();
        Matcher m = UNIT.matcher(text);
        if (m.matches()) return convertedQuantity(m);
        // Preserve the seller's size when the whole row is a size + jin range.
        // Do not derive a size from a weight or join adjacent OCR rows.
        if (!text.endsWith("斤") || src.indexOf('\n') >= 0 || src.indexOf('\r') >= 0) return null;
        Matcher size = SIZE_WEIGHT.matcher(optionText(text));
        if (!size.matches()) return null;
        m = UNIT.matcher(size.group(2));
        if (!m.matches() || m.group(2) == null || !"斤".equals(m.group(3))
                || parseNum(m.group(1)) >= parseNum(m.group(2))) return null;
        String weight = convertedQuantity(m);
        return weight == null ? null : size.group(1).replace(" ", "") + " " + weight;
    }

    // A second OCR pass may recover dropped characters. Never infer the
    // missing separator or unit from neighbouring numbers alone.
    static boolean retryWeight(String suspect, String other) {
        if (suspect.length() > 32 || other.length() > 32) return false;
        String good = normalize(other).trim();
        Matcher m = UNIT.matcher(good);
        if (!m.matches() || m.group(2) == null || !"斤".equals(m.group(3))
                || m.group(4) != null || convertedQuantity(m) == null) return false;
        String raw = normalize(suspect).replace(" ", "");
        return raw.matches("[0-9]{2,3}" + SEPARATOR + "?[0-9]{2,3}厅?")
                && (raw.startsWith(m.group(2)) || raw.replace("厅", "").endsWith(m.group(1)));
    }

    static String verifiedWeight(String first, String second) {
        if (second == null || second.length() > 32) return null;
        String text = normalize(second).trim();
        Matcher m = UNIT.matcher(text);
        if (!m.matches() || m.group(2) == null || !"斤".equals(m.group(3))
                || m.group(4) != null || convertedQuantity(m) == null) return null;
        return normalize(first).replaceAll("[^0-9]", "").equals(m.group(1) + m.group(2)) ? text : null;
    }

    private static String convertedQuantity(Matcher m) {
        double lo = parseNum(m.group(1));
        double half = m.group(4) == null ? 0 : 0.5;
        return m.group(2) == null ? convert(lo + half, m.group(3))
                : convertRange(lo, parseNum(m.group(2)) + half, m.group(3));
    }

    /**
     * Append unit conversions found in the block, e.g.
     * "净重1.5公斤" -> " (1500g)", "500毫升" -> " (500ml)",
     * "长30厘米" -> " (30cm)". Shares the price-conversion toggle.
     */
    static String unitSuffix(String src) {
        String text = quantityText(src);
        Matcher m = UNIT.matcher(text);
        StringBuilder out = new StringBuilder();
        int count = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (m.find() && count < 4) {
            // Do not mistake the end of a malformed range for a single quantity.
            if (RANGE_LEFT.matcher(text).region(Math.max(0, m.start() - 4), m.start()).find()) continue;
            String conv = convertedQuantity(m);
            if (conv == null || !seen.add(conv)) continue;
            out.append(count == 0 ? " (" : ", ").append(conv);
            count++;
        }
        return count == 0 ? "" : out.append(")").toString();
    }

    private static double parseNum(String s) {
        return Double.parseDouble(s.replace(",", ""));
    }

    /** Convert one value to a familiar unit label, or null to skip. */
    private static String convert(double v, String unit) {
        if (v <= 0 || v > 100000000) return null;
        switch (unit) {
            case "英寸": return trimNum(v * 2.54) + "cm";
            case "斤": return grams(v * 500);
            case "两": return grams(v * 50);
            case "克": return grams(v);
            case "千克": case "公斤": return grams(v * 1000);
            case "毫升": return volume(v);
            case "升": return volume(v * 1000);
            case "厘米": return trimNum(v) + "cm";
            case "毫米": return trimNum(v) + "mm";
            case "米": return trimNum(v) + "m";
            case "平方米": return trimNum(v) + "㎡";
            default: return null;
        }
    }

    private static String convertRange(double lo, double hi, String unit) {
        String a = convert(lo, unit), b = convert(hi, unit);
        if (a == null || b == null) return null;
        // Same trailing unit label: "500g-1000g" -> "500-1000g".
        int i = a.length();
        while (i > 0 && !Character.isDigit(a.charAt(i - 1))) i--;
        int j = b.length();
        while (j > 0 && !Character.isDigit(b.charAt(j - 1))) j--;
        if (i < a.length() && a.substring(i).equals(b.substring(j))) {
            return a.substring(0, i) + "-" + b;
        }
        return a + "-" + b;
    }

    /** Grams up to 10kg (familiar for food), kg above that. */
    private static String grams(double g) {
        if (g >= 10_000) return trimNum(g / 1000) + "kg";
        return trimNum(g) + "g";
    }

    /** Millilitres below 1L, litres above. */
    private static String volume(double ml) {
        if (ml >= 1000) return trimNum(ml / 1000) + "L";
        return trimNum(ml) + "ml";
    }

    private static String trimNum(double v) {
        if (v == Math.floor(v)) return String.format(java.util.Locale.KOREA, "%,d", (long) v);
        return String.valueOf(Math.round(v * 100) / 100.0);
    }
}
