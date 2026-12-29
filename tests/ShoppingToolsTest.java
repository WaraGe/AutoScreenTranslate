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
        for (String invalid : new String[]{"¥12,34","¥1.299","¥0","¥","12GB+256GB","满200减20"})
            assert ShoppingTools.priceLabel(invalid,190)==null : invalid;
        assert "펜 미포함".equals(ShoppingTools.glossary("不 含 笔"));
        assert "펜 포함".equals(ShoppingTools.glossary("含笔"));
        assert "미개봉".equals(ShoppingTools.glossary("未拆封"));
        assert "배송비 별도".equals(ShoppingTools.glossary("不包邮"));
        assert ShoppingTools.glossary("可能不含笔")==null;
        assert " (32.26cm)".equals(ShoppingTools.unitSuffix("12.7英寸"));
        assert " (27.94-33.02cm)".equals(ShoppingTools.unitSuffix("11-13英寸"));
        java.util.Map<String,String> t = ShoppingTools.parseTerms("购物车=카트\n笔=펜\n");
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
        assert ShoppingTools.splitOptions("红色\n黑色", colors, t, false);
        assert ShoppingTools.splitOptions("购物车\n￥２９９", java.util.Arrays.asList("购物车","￥２９９"), t, true);
        assert !ShoppingTools.splitOptions("购物车\n￥２９９", java.util.Arrays.asList("购物车","￥２９９"), t, false);
        assert !ShoppingTools.splitOptions("购物车\n满200减20元", java.util.Arrays.asList("购物车","满200减20元"), t, true);
        assert !ShoppingTools.splitOptions("红色\n黑色套装", java.util.Arrays.asList("红色","黑色套装"), t, true);
        assert !ShoppingTools.splitOptions("红色\n黑色套装", colors, t, true);
        assert !ShoppingTools.splitOptions("不\n含笔", java.util.Arrays.asList("不","含笔"), t, true);
        assert !ShoppingTools.splitOptions("红色\n黑色", colors, ShoppingTools.parseTerms("红色黑色=두 가지 색상"), true);
        assert ShoppingTools.splitOptions("红色\n果色", java.util.Arrays.asList("红色","果色"), t, true);
        assert !ShoppingTools.splitOptions("红色\n果色套装", java.util.Arrays.asList("红色","果色套装"), t, true);
        assert ShoppingTools.shortColor("果 色");
        assert !ShoppingTools.knownColor("果色");
        assert !ShoppingTools.knownColor("颜色");
        assert !ShoppingTools.knownColor("黑色外套");
        assert ShoppingTools.knownColor("黑 色");
        assert ShoppingTools.splitOptions("笔\n黑色", java.util.Arrays.asList("笔","黑色"), t, true);
        assert "장바구니".equals(ShoppingTools.glossary("购 物 车"));
    }
}
