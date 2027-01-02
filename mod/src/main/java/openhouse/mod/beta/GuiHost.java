package openhouse.mod.beta;

public interface GuiHost {
    void slot_click(int x, int y, int btn);
    void slot_release(int x, int y, int btn);
    void slot_key(char c, int key);
    void draw_slots(int x, int y, float pt);
    void draw_held(int x, int y, float pt);

    default boolean has_back() { return false; }
}
