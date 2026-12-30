package io.github.warage.autoscreentranslate;
public final class ShopSettingsTest {
    public static void main(String[] args) {
        assert ShopSettings.supports("com.taobao.taobao", false, false);
        assert !ShopSettings.supports("com.xunmeng.pinduoduo", false, true);
        assert ShopSettings.supports("com.xunmeng.pinduoduo", true, false);
        assert ShopSettings.supports("com.alibaba.wireless", false, true);
        assert !ShopSettings.supports("com.alibaba.wireless.fake", true, true);
        assert ShopSettings.inset(1000, 20) == 200;
        assert ShopSettings.inset(1000, 97) == 450;
        assert ShopSettings.inset(1080, -1) == 0;
        assert ShopSettings.spec("8GB+128GB");
        assert ShopSettings.spec("500 ml");
        assert !ShopSettings.spec("12345");
        assert ShopSettings.spec("Adapter 65W (USB)");
        assert !ShopSettings.spec("65\nW");
        assert !ShopSettings.spec("120Hz\n144Hz");
        String digits = new String(new char[16384]).replace('\0', '8');
        assert !ShopSettings.spec(digits + "X");
        assert ShopSettings.spec(digits + "X 144Hz");
        assert ShopSettings.row("8GB","8GB").equals("8GB");
        assert ShopSettings.row("红色","빨강").contains("红色");
        System.out.println("ShopSettingsTest passed");
    }
}
