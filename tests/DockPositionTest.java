package io.github.warage.autoscreentranslate;
public final class DockPositionTest {
    public static void main(String[] args) {
        assert DockPosition.clamp(-10,1080,200)==0;
        assert DockPosition.clamp(100,1080,200)==100;
        assert DockPosition.clamp(2000,1080,200)==880;
        assert DockPosition.clamp(900,700,200)==500;
        assert DockPosition.clamp(50,100,200)==0;
        System.out.println("DockPositionTest passed");
    }
}
