package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import openhouse.mod.beta.SEntity;

public class RenderEntity extends Render {
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { renderOffsetAABB(SEntity.get_boundingBox(e), x - e.xo, y - e.yo, z - e.zo); }
}
