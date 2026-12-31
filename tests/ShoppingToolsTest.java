package io.github.warage.autoscreentranslate;
public class ShoppingToolsTest {
    public static void main(String[] args) {
        java.util.Locale.setDefault(java.util.Locale.KOREA);
        for (String s:new String[]{"1-20斤","500~1000毫升","150克 50克","1-2斤"})
            System.out.println(s+ShoppingTools.unitSuffix(s));
        assert " (500g-10kg)".equals(ShoppingTools.unitSuffix("1-20斤"));
        assert " (500ml-1L)".equals(ShoppingTools.unitSuffix("500~1000毫升"));
        assert " (150g, 50g)".equals(ShoppingTools.unitSuffix("150克 50克 150克"));
        assert " (500-1,000g)".equals(ShoppingTools.unitSuffix("1-2斤"));
        assert " (750g)".equals(ShoppingTools.unitSuffix("1斤半"));
        assert " (1.5L)".equals(ShoppingTools.unitSuffix("1升半"));
        assert " (500-1,250g)".equals(ShoppingTools.unitSuffix("1-2斤半"));
        assert " (500g)".equals(ShoppingTools.unitSuffix("1斤半价"));
        assert " (1,000g)".equals(ShoppingTools.unitSuffix("1,000克"));
        assert " (1,000g)".equals(ShoppingTools.unitSuffix("２斤"));
        assert " (250g)".equals(ShoppingTools.unitSuffix("0.5斤"));
        for (String invalid : new String[]{"1,2斤", "1,,000克", "1.2.3升", "12,34斤", "1,2-3斤", "12,34 - 1,000克"})
            assert "".equals(ShoppingTools.unitSuffix(invalid)) : invalid;
        assert "≈56,810원".equals(ShoppingTools.priceLabel("¥ 299.00",190));
        assert "≈2,280,000원".equals(ShoppingTools.priceLabel("1.2万元",190));
        assert ShoppingTools.priceLabel("12GB + 256GB",190)==null;
        for (String range : new String[]{"¥99-199","99~199元","￥９９～１９９","99元至199元","CNY99–CNY199"})
            assert "≈18,810~37,810원".equals(ShoppingTools.priceLabel(range,190)) : range;
        assert "≈2,280,000~2,850,000원".equals(ShoppingTools.priceLabel("1.2-1.5万元",190));
        assert "≈246,810~303,810원".equals(ShoppingTools.priceLabel("￥1,299–￥1,599",190));
        assert "≈56,810원 / ≈75,810원".equals(ShoppingTools.priceLabel("299元 399元",190));
        assert "≈24,510원".equals(ShoppingTools.priceLabel("¥１２９",190));
        for (String invalid : new String[]{"¥12,34","¥1.299","0-199元","12,34 - 299元","¥99-¥12,34",
                "99元至0元","99-99999999元","99元-199","99至￥199","¥0","¥","12GB+256GB","满200减20"})
            assert ShoppingTools.priceLabel(invalid,190)==null : invalid;
        assert "펜 미포함".equals(ShoppingTools.glossary("不 含 笔"));
        assert "펜 포함".equals(ShoppingTools.glossary("含笔"));
        assert "미개봉".equals(ShoppingTools.glossary("未拆封"));
        assert "배송비 별도".equals(ShoppingTools.glossary("不包邮"));
        assert ShoppingTools.glossary("可能不含笔")==null;
        assert " (32.26cm)".equals(ShoppingTools.unitSuffix("12.7英寸"));
        assert " (27.94-33.02cm)".equals(ShoppingTools.unitSuffix("11-13英寸"));
        java.util.Map<String,String> t = ShoppingTools.parseTerms("购物车=카트\n笔=펜\n");
        for (String sep : new String[]{"至","—","–","－","−","~","～","-"}) {
            String repeated = "１００ 斤 " + sep + " １２０ 斤";
            assert "50-60kg".equals(ShoppingTools.unitOption(repeated)) : repeated;
            assert " (50-60kg)".equals(ShoppingTools.unitSuffix("建议体重" + repeated));
            String weight = "１００ " + sep + " １２０斤";
            assert "50-60kg".equals(ShoppingTools.unitOption(weight)) : weight;
            assert " (50-60kg)".equals(ShoppingTools.unitSuffix("建议体重" + weight));
            assert "".equals(ShoppingTools.unitSuffix("1,2 " + sep + " 3斤"));
        }
        assert "27.94-33.02cm".equals(ShoppingTools.unitOption("11–13英寸"));
        assert "500ml-1L".equals(ShoppingTools.unitOption("500至1000毫升"));
        assert "750g".equals(ShoppingTools.unitOption("1斤半"));
        assert "500-1,250g".equals(ShoppingTools.unitOption("1至2斤半"));
        for (String invalid : new String[]{"1斤半价","0至120斤","1,2至3斤","净重1斤","1斤装","1斤 2斤","100至"})
            assert ShoppingTools.unitOption(invalid) == null : invalid;
        assert "27.94-33.02cm".equals(ShoppingTools.unitOption("11英寸至13英寸"));
        assert "500ml-1L".equals(ShoppingTools.unitOption("500毫升~1000毫升"));
        assert "500-1,250g".equals(ShoppingTools.unitOption("1斤至2斤半"));
        assert "1,000-2,000g".equals(ShoppingTools.unitOption("1,000克-2,000克"));
        assert " (50-60kg, 60-70kg)".equals(ShoppingTools.unitSuffix("100斤至120斤 120斤至140斤"));
        assert " (1m, 20cm)".equals(ShoppingTools.unitSuffix("1米-20厘米"));
        for (String bad : new String[]{"1米-20厘米", "1斤-2克", "1斤-2", "1斤 2斤", "1斤-2斤半价",
                "1.2.3斤至2斤", "1斤至2,34斤", "0斤至2斤", "1斤至2斤至3斤", "1斤至2斤装"})
            assert ShoppingTools.unitOption(bad) == null : bad;
        java.util.List<String> repeatedRows = java.util.Arrays.asList("100斤至120斤","120斤至140斤");
        String repeatedBlock = String.join("\n", repeatedRows);
        assert ShoppingTools.splitOptions(repeatedBlock, repeatedRows, t, true, false);
        assert !ShoppingTools.splitOptions(repeatedBlock, repeatedRows, t, false, true);
        assert !ShoppingTools.splitOptions(repeatedBlock, repeatedRows,
                ShoppingTools.parseTerms("100斤至120斤120斤至140斤=두 치수"), true, true);
        java.util.List<String> weights = java.util.Arrays.asList("100至120斤","120至140斤");
        String weightBlock = String.join("\n", weights);
        assert ShoppingTools.splitOptions(weightBlock,weights,t,true,false);
        assert !ShoppingTools.splitOptions(weightBlock,weights,t,false,true);
        assert !ShoppingTools.splitOptions(weightBlock,weights,
                ShoppingTools.parseTerms("100至120斤120至140斤=두 옵션"),true,true);
        assert !ShoppingTools.splitOptions("100至\n120斤",java.util.Arrays.asList("100至","120斤"),t,true,true);
        for (String raw : new String[]{"100至120厅", "100120", "100至120"}) {
            assert ShoppingTools.retryWeight(raw, "120至140斤");
            assert "100至120斤".equals(ShoppingTools.verifiedWeight(raw, "100至120斤"));
            for (String wrong : new String[]{null, raw, "100至125斤", "100至120克", "100至120斤装"})
                assert ShoppingTools.verifiedWeight(raw, wrong) == null;
        }
        assert !ShoppingTools.retryWeight("100120", "200至220斤");
        assert !ShoppingTools.retryWeight("100120", "120至140克");
        assert !ShoppingTools.retryWeight("100号120", "120至140斤");
        for (String price : new String[]{"299元","￥ ２９９","299人民币","人民币299","299块钱"})
            assert "".equals(ShoppingTools.priceCaption(price,t,false)) : price;
        for (String range : new String[]{"99-199元","99 元 至 199 元","¥99～199","￥９９－１９９元",
                "99−199元","CNY99–CNY199","99元—￥199"}) {
            assert "".equals(ShoppingTools.priceCaption(range,t,false)) : range;
            assert "≈18,810~37,810원".equals(ShoppingTools.priceLabel(range,190)) : range;
        }
        assert "정가".equals(ShoppingTools.priceCaption("原价： 399 元",t,true));
        assert "정가".equals(ShoppingTools.priceCaption("原价：399至499元",t,true));
        assert "실구매가".equals(ShoppingTools.priceCaption("到 手 价 1.2-1.5万元",t,true));
        assert "카트".equals(ShoppingTools.priceCaption("购物车 ￥1,299–￥1,599",t,true));
        assert ShoppingTools.priceCaption("原价399至499元",t,false)==null;
        java.util.List<String> ranges = java.util.Arrays.asList("原价399至499元","到手价299至399元");
        String rangeBlock = String.join("\n",ranges);
        assert ShoppingTools.splitOptions(rangeBlock,ranges,t,true,true);
        assert !ShoppingTools.splitOptions(rangeBlock,ranges,t,true,false);
        assert !ShoppingTools.splitOptions(rangeBlock,ranges,t,false,true);
        assert !ShoppingTools.splitOptions(rangeBlock,ranges,
                ShoppingTools.parseTerms("原价399至499元到手价299至399元=두 가격"),true,true);
        assert ShoppingTools.splitOptions("99-199元\n299元",java.util.Arrays.asList("99-199元","299元"),t,true,false);
        assert !ShoppingTools.splitOptions("99-\n199元",java.util.Arrays.asList("99-","199元"),t,true,true);
        // Long OCR padding must not cause nested whitespace backtracking on the UI thread.
        String padding = String.join("", java.util.Collections.nCopies(200, " \t　\u00a0"));
        long start = System.nanoTime();
        assert "≈190원".equals(ShoppingTools.priceLabel("¥1" + padding + "x",190));
        assert "≈18,810~37,810원".equals(ShoppingTools.priceLabel("99" + padding + "-199元",190));
        assert "≈56,810원 / ≈75,810원".equals(ShoppingTools.priceLabel("299元" + padding + "399元",190));
        long elapsed = (System.nanoTime() - start) / 1_000_000;
        assert elapsed < 2000 : "Price padding stalled for " + elapsed + " ms";
        System.out.println("Price range and padding checks passed in " + elapsed + " ms");
        assert "실구매가".equals(ShoppingTools.priceCaption("到 手 价 ￥２９９",t,true));
        assert "쿠폰 적용가".equals(ShoppingTools.priceCaption("券后价:299.00元",t,true));
        assert "카트".equals(ShoppingTools.priceCaption("购物车 299元",t,true));
        assert ShoppingTools.priceCaption("原价399元",t,false)==null;
        for (String invalid : new String[]{"原价299","原价299元起送","原价0元起","299起","299元起拍","￥99999999起","满200减20元","不满299元",
                "299元 399元","99-199元起","0-199元","99-99999999元","99元-199","99至￥199","定金100元尾款300元","运费另付10元","12GB+256GB"})
            assert ShoppingTools.priceCaption(invalid,t,true)==null : invalid;
        for (String sizes : new String[]{"2XL\n3XL", "XS\nXL", "２ＸＬ\n３ＸＬ", "S\nM\nL", "L\nXL\nXXL"}) {
            assert ShoppingTools.splitOptions(sizes, java.util.Arrays.asList(sizes.split("\n")), t, false, false) : sizes;
        }
        assert ShoppingTools.specOption("2 XL");
        assert ShoppingTools.specOption("XXL");
        for (String other : new String[]{"M", "L", "X", "2X", "0XL", "XL起", "XML", "S/M", "2XL\n3XL", "X L"})
            assert !ShoppingTools.specOption(other) : other;
        assert !ShoppingTools.splitOptions("S\n65W",java.util.Arrays.asList("S","65W"),t,false,false);
        assert !ShoppingTools.splitOptions("2XL\n3XL",java.util.Arrays.asList("2XL","3XL"),
                ShoppingTools.parseTerms("2XL3XL=묶음"),true,true);
        String chart = "XL 100至120斤\n2XL 120斤至140斤";
        assert ShoppingTools.splitOptions(chart,java.util.Arrays.asList(chart.split("\n")),t,true,false);
        assert !ShoppingTools.splitOptions(chart,java.util.Arrays.asList(chart.split("\n")),t,false,false);
        assert "XL 50-60kg".equals(ShoppingTools.unitOption("XL 100至120斤"));
        assert "2XL 60-70kg".equals(ShoppingTools.unitOption("２ＸＬ 120斤至140斤"));
        assert "M 45-50kg".equals(ShoppingTools.unitOption("M90~100斤"));
        for (String bad : new String[]{"XL\n100至120斤","XL 120-100斤","XL 0至100斤","M 1斤","XL 100-120克",
                "XL 100-120", "XL 100至120斤起","XL 100~120斤 299元","XXL 1,2至120斤"})
            assert ShoppingTools.unitOption(bad) == null : bad;

        for (String spec : new String[]{"8GB + 128GB","12G+256G","16gb＋1TB","１２ GB + ２５６ GB","512GB","1T"})
            assert ShoppingTools.specOption(spec) : spec;
        for (String other : new String[]{"8","5G网络","12GB+","8GB/256GB","0GB","12GB+128","12GB 256GB","128GB起","128GB\n256GB"})
            assert !ShoppingTools.specOption(other) : other;
        for (String pair : new String[]{"120Hz\n144Hz", "65W\n100W", "5000mAh\n10,000 mAh",
                "８０Ｗ\n１２０Ｗ", "０．５Ｌ\n750ml", "10.5 cm\n120 mm", "１２８ＧＢ\n２５６ＧＢ",
                "2kg\n3kg", "50Wh\n70Wh", "512MB\n1GB"}) {
            java.util.List<String> lines = java.util.Arrays.asList(pair.split("\n"));
            assert ShoppingTools.splitOptions(pair, lines, t, false, false) : pair;
            assert ShoppingTools.splitOptions(pair, lines, t, true, true) : pair;
        }
        assert !ShoppingTools.splitOptions("65W\n100W", java.util.Arrays.asList("65W","100W"),
                ShoppingTools.parseTerms("65W100W=충전기 세트"), false, true);
        for (String other : new String[]{"65W+", "支持65W", "120Hz模式", "0W", "0.00 L",
                "65\nW", "1,2kg", "A65W", "50-60kg", "10W/20W", "1.2.3L"}) {
            assert !ShoppingTools.specOption(other) : other;
            assert !ShoppingTools.splitOptions(other + "\n100W", java.util.Arrays.asList(other,"100W"),
                    t, false, false) : other;
        }
        java.util.List<String> capacities = java.util.Arrays.asList("8GB+128GB", "12GB+256GB");
        String both = String.join("\n", capacities);
        assert ShoppingTools.splitOptions(both, capacities, t, false, false);
        assert ShoppingTools.splitOptions(both, capacities, t, true, true);
        assert !ShoppingTools.splitOptions(both, capacities,
                ShoppingTools.parseTerms("8GB+128GB12GB+256GB=두 구성"), true, true);
        assert ShoppingTools.splitOptions("黑色\n128GB", java.util.Arrays.asList("黑色","128GB"), t, false, true);
        assert !ShoppingTools.splitOptions("黑色\n128GB", java.util.Arrays.asList("黑色","128GB"), t, true, false);
        assert !ShoppingTools.splitOptions("红色\n黑色", java.util.Arrays.asList("红色","黑色"), t, true, false);
        assert ShoppingTools.splitOptions("128GB\n299元", java.util.Arrays.asList("128GB","299元"), t, true, false);
        assert !ShoppingTools.splitOptions("128GB\n299元", java.util.Arrays.asList("128GB","299元"), t, false, true);
        assert !ShoppingTools.splitOptions("8GB+\n128GB", java.util.Arrays.asList("8GB+","128GB"), t, true, true);
        java.util.List<String> offers = java.util.Arrays.asList("原价399元","到手价299元");
        String offerBlock = "原价399元\n到手价299元";
        assert ShoppingTools.splitOptions(offerBlock,offers,t,true, true);
        assert !ShoppingTools.splitOptions(offerBlock,offers,t,false, true);
        assert !ShoppingTools.splitOptions(offerBlock,offers,ShoppingTools.parseTerms("原价399元到手价299元=할인"),true, true);
        assert ShoppingTools.splitOptions("299元\n399元",java.util.Arrays.asList("299元","399元"),t,true, true);
        for (String offer : new String[]{"299元起", "￥ ２９９ 起 ", "299.00 元　起", "CNY299起"}) {
            assert "≈56,810원부터".equals(ShoppingTools.priceLabel(offer,190)) : offer;
            assert "".equals(ShoppingTools.priceCaption(offer,t,false)) : offer;
        }
        assert "정가".equals(ShoppingTools.priceCaption("原价299元起",t,true));
        assert "실구매가".equals(ShoppingTools.priceCaption("到手价：299元 起",t,true));
        assert ShoppingTools.priceCaption("到手价299元起",t,false) == null;
        assert ShoppingTools.priceLabel("99-199元起",190) == null;
        assert ShoppingTools.priceLabel("299元起送",190).equals("≈56,810원");
        assert "≈56,810원 / ≈56,810원부터".equals(ShoppingTools.priceLabel("299元 299元起",190));
        String mixed = "299元\n399元起";
        java.util.List<String> mixedRows = java.util.Arrays.asList("299元","399元起");
        assert ShoppingTools.splitOptions(mixed,mixedRows,t,true,false);
        assert !ShoppingTools.splitOptions(mixed,mixedRows,t,false,true);
        assert !ShoppingTools.splitOptions(mixed,mixedRows,ShoppingTools.parseTerms("299元399元起=특가"),true,true);
        assert !ShoppingTools.splitOptions("299元\n399元起送",java.util.Arrays.asList("299元","399元起送"),t,true,true);
        System.out.println("Starting price checks passed");
        assert "카트".equals(ShoppingTools.translateTerm("购 物车",t));
        assert "펜".equals(ShoppingTools.translateTerm("笔",t));
        assert "미개봉".equals(ShoppingTools.translateTerm("未拆封",t));
        assert ShoppingTools.parseTerms("").isEmpty();
        for (String invalid : new String[]{"x", "x=", "=x", "笔=펜\n笔=다른 펜"}) {
            try { ShoppingTools.parseTerms(invalid); throw new AssertionError(invalid); }
            catch (IllegalArgumentException ok) {}
        }
        assert "빨강".equals(ShoppingTools.glossary("红"));
        assert "검정".equals(ShoppingTools.glossary("黑"));
        assert "흰색".equals(ShoppingTools.glossary("白"));
        assert ShoppingTools.glossary("红色套装")==null;
        assert "검정".equals(ShoppingTools.translateTerm("黑 色",t));
        assert "빨강".equals(ShoppingTools.translateTerm("红色",t));
        java.util.List<String> colors = java.util.Arrays.asList("红色","黑色");
        assert ShoppingTools.splitOptions("红色\n黑色", colors, t, false, true);
        assert ShoppingTools.splitOptions("购物车\n￥２９９", java.util.Arrays.asList("购物车","￥２９９"), t, true, true);
        assert !ShoppingTools.splitOptions("购物车\n￥２９９", java.util.Arrays.asList("购物车","￥２９９"), t, false, true);
        assert !ShoppingTools.splitOptions("购物车\n满200减20元", java.util.Arrays.asList("购物车","满200减20元"), t, true, true);
        assert !ShoppingTools.splitOptions("红色\n黑色套装", java.util.Arrays.asList("红色","黑色套装"), t, true, true);
        assert !ShoppingTools.splitOptions("红色\n黑色套装", colors, t, true, true);
        assert !ShoppingTools.splitOptions("不\n含笔", java.util.Arrays.asList("不","含笔"), t, true, true);
        assert !ShoppingTools.splitOptions("红色\n黑色", colors, ShoppingTools.parseTerms("红色黑色=두 가지 색상"), true, true);
        assert ShoppingTools.splitOptions("红色\n果色", java.util.Arrays.asList("红色","果色"), t, true, true);
        assert !ShoppingTools.splitOptions("红色\n果色套装", java.util.Arrays.asList("红色","果色套装"), t, true, true);
        assert ShoppingTools.shortColor("果 色");
        assert !ShoppingTools.knownColor("果色");
        assert !ShoppingTools.knownColor("颜色");
        assert !ShoppingTools.knownColor("黑色外套");
        assert ShoppingTools.knownColor("黑 色");
        assert ShoppingTools.splitOptions("笔\n黑色", java.util.Arrays.asList("笔","黑色"), t, true, true);
        assert "장바구니".equals(ShoppingTools.glossary("购 物 车"));
    }
}
