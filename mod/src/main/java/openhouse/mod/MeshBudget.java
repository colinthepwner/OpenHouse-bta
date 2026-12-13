package openhouse.mod;

public final class MeshBudget {
    private MeshBudget() { }
    public static final boolean ON = openhouse.gate.Speed.on("meshbudget");

    static final long BUDGET_NS = (long) (Double.parseDouble(System.getProperty("openhouse.meshbudget.ms", "4")) * 1_000_000L);
    static long spent;
    static int far_done;
    public static long held;

    public static void frame() { spent = 0; far_done = 0; }

    public static boolean go_far() {
        if (far_done > 0 && spent >= BUDGET_NS) { held++; return false; }
        return true;
    }
    public static void spent(long ns, boolean far) { spent += ns; if (far) far_done++; }
}
