package openhouse.mod.beta.client;

import net.minecraft.client.render.block.model.BlockModelStandard;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelStandard;
import org.useless.dragonfly.DisplayPos;

final class Pose {
    private Pose() { }

    static final DisplayPos SLOT = new DisplayPos(0f, 0f, 0f, 30f, 315f, 0f, 0.625f, 0.625f, 0.625f);
    static void slot(BlockModelStandard<?> m) { m.setDisplayPos("gui", SLOT); }
    static void tool(ItemModelStandard m) {
        m.setDisplayPos("firstperson_righthand", ItemModelDispatcher.HANDHELD_FIRST_PERSON_RIGHT_HAND);
        m.setDisplayPos("firstperson_lefthand", ItemModelDispatcher.HANDHELD_FIRST_PERSON_LEFT_HAND);
        m.setDisplayPos("thirdperson_righthand", ItemModelDispatcher.HANDHELD_THIRD_PERSON_RIGHT_HAND);
        m.setDisplayPos("thirdperson_lefthand", ItemModelDispatcher.HANDHELD_THIRD_PERSON_LEFT_HAND);
    }
    static boolean like_tool(ItemModelStandard m) { return m.getDisplayPos("thirdperson_righthand") == ItemModelDispatcher.HANDHELD_THIRD_PERSON_RIGHT_HAND; }
}
