package openhouse.mod.beta.game;

public class Timer {
    public float ticksPerSecond, renderPartialTicks, timerSpeed = 1f, elapsedPartialTicks;
    public int elapsedTicks;
    public Timer(float tps) { ticksPerSecond = tps; }
    public void updateTimer() { }
}
