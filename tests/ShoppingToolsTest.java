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
        assert "≈56,810원".equals(ShoppingTools.priceLabel("¥ 299.00",190));
        assert "≈2,280,000원".equals(ShoppingTools.priceLabel("1.2万元",190));
        assert ShoppingTools.priceLabel("12GB + 256GB",190)==null;
        assert "장바구니".equals(ShoppingTools.glossary("购 物 车"));
    }
}
