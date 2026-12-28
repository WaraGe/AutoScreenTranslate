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
        System.out.println("UpdateScheduleTest passed");
    }
}
