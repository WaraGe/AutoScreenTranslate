package io.github.warage.autoscreentranslate;
public final class DockPositionTest {
    public static void main(String[] args) {
        assert DockPosition.clamp(-10,1080,200)==0;
        assert DockPosition.clamp(100,1080,200)==100;
        assert DockPosition.clamp(2000,1080,200)==880;
        assert DockPosition.clamp(900,700,200)==500;
        assert DockPosition.clamp(50,100,200)==0;
        assert DockPosition.oppositeEdge(24, 1080, 200, 32) == 848;
        assert DockPosition.oppositeEdge(848, 1080, 200, 32) == 32;
        assert DockPosition.oppositeEdge(440, 1080, 200, 32) == 848;
        assert DockPosition.oppositeEdge(0, 100, 96, 32) == 3;
        assert DockPosition.oppositeEdge(0, 100, 200, 32) == 0;
        System.out.println("DockPositionTest passed");
    }
}
