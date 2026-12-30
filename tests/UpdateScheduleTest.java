package io.github.warage.autoscreentranslate;
public class UpdateScheduleTest {
    public static void main(String[] args) {
        long t = 1800000000000L, minute = 60000;
        assert UpdateSchedule.shouldCheck(t,0,0,false);
        assert !UpdateSchedule.shouldCheck(t,t-minute,0,false);
        assert !UpdateSchedule.shouldCheck(t,0,t-minute,false);
        assert UpdateSchedule.shouldCheck(t,0,t-15*minute,false);
        assert UpdateSchedule.shouldCheck(t,t-24*60*minute,0,false);
        assert UpdateSchedule.shouldCheck(t,t-minute,t-minute,true);
        assert UpdateSchedule.shouldCheck(t,t+minute,t+minute,false);
        String root = "https://github.com/WaraGe/AutoScreenTranslate/releases/";
        String page = root + "tag/v0.2.10";
        String name = "AutoScreenTranslate-0.2.10.apk";
        String url = root + "download/v0.2.10/" + name;
        UpdateRelease r = UpdateRelease.parse("v0.2.10", page);
        assert r != null && r.matches(name, url);
        assert r.newerThan("0.2.9") && !r.newerThan("0.2.10") && !r.newerThan("0.3.0");
        assert !r.matches(name.replace(".apk", "-test.apk"), url);
        assert !r.matches(name, url.replace("v0.2.10/", "v0.2.9/"));
        assert !r.matches(name, url + "?redirect=1");
        assert !r.matches(name, url.replace("WaraGe", "other"));
        assert UpdateRelease.parse("0.2.10", root + "tag/0.2.10") != null;
        assert UpdateRelease.parse("v0.2.9", page) == null;
        assert UpdateRelease.parse("v0.2.10", page + "/../other") == null;
        for (String tag : new String[] {"v0.2.10-rc1", "v0.2", "0.2.9999999999", "vv0.2.10", ""})
            assert UpdateRelease.parse(tag, root + "tag/" + tag) == null;
        String marker = "AST-SIGNER: 76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6";
        assert UpdateRelease.hasMarker("notes\r\n" + marker + "\r\n");
        assert !UpdateRelease.hasMarker("invalid " + marker);
        assert !UpdateRelease.hasMarker(marker + "0");

        System.out.println("UpdateScheduleTest passed");
    }
}
