package openhouse.mod;

final class Took {
    private Took() { }
    static long at = System.currentTimeMillis();
    static { try { at = java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime(); } catch (Throwable ignored) { } }
    static final StringBuilder all = new StringBuilder();
    static synchronized void lap(String what) {
        long now = System.currentTimeMillis(), ms = now - at;
        at = now;
        if (ms >= 50) all.append(all.length() == 0 ? "" : ", ").append(what).append(' ').append(ms);
    }
    static synchronized void say(String head) {
        if (all.length() > 0) OpenHousePreLaunch.LOG.info("{} (ms): {}", head, all);
        all.setLength(0);
    }
}
