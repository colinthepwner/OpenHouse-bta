package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.guidebook.GuidebookPage;
import net.minecraft.client.gui.guidebook.GuidebookSection;
import net.minecraft.client.gui.guidebook.GuidebookSections;
import net.minecraft.client.gui.guidebook.index.GuidebookSectionIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = GuidebookSectionIndex.class, remap = false)
public abstract class GuidebookEmptyMixin {
    @ModifyExpressionValue(method = { "getLines", "initPages" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/guidebook/GuidebookSections;getSectionList()Ljava/util/List;"), require = 0)
    private List<GuidebookSection> openhouse$no_empty(List<GuidebookSection> all) {
        List<GuidebookSection> out = new ArrayList<>(all.size());
        for (GuidebookSection s : all) {

            if (s == GuidebookSections.COVER || s == GuidebookSections.INDEX) { out.add(s); continue; }
            try {
                List<GuidebookPage> p = s.getPages();
                if (p != null && !p.isEmpty()) out.add(s);
            } catch (RuntimeException ignored) { }
        }
        return out;
    }
}
