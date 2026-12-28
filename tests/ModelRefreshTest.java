package io.github.warage.autoscreentranslate;
public final class ModelRefreshTest {
    public static void main(String[] args) {
        assert ModelRefresh.shouldRefresh(true,false,false,true);
        assert !ModelRefresh.shouldRefresh(false,false,false,true);
        assert !ModelRefresh.shouldRefresh(true,true,false,true);
        assert !ModelRefresh.shouldRefresh(true,false,true,true);
        assert !ModelRefresh.shouldRefresh(true,false,false,false);
        System.out.println("ModelRefreshTest passed");
    }
}
