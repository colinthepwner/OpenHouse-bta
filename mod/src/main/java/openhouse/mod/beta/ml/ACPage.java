package openhouse.mod.beta.ml;

import openhouse.mod.beta.game.Block;

import java.util.ArrayList;
import java.util.Random;

@SuppressWarnings({"rawtypes", "unchecked"})
public class ACPage {
    private static int next = 1;
    public final int id;
    public final String title;
    public ArrayList list = new ArrayList();
    public ACPage() { id = 0; title = "Minecraft"; SAPI.acPageAdd(this); }
    public ACPage(String s) { id = next++; title = s; SAPI.acPageAdd(this); }
    public void addAchievements(net.minecraft.core.achievement.Achievement... a) { for (Object o : a) if (o != null) list.add(o); }

    public int bgGetSprite(Random r, int x, int y) {
        int l = r.nextInt(1 + y) + y / 2;
        Block b = l > 37 || y == 35 ? Block.bedrock : l == 22 ? r.nextInt(2) != 0 ? Block.oreRedstone : Block.oreDiamond : l == 10 ? Block.oreIron : l == 8 ? Block.oreCoal : l > 4 ? Block.stone : l > 0 ? Block.dirt : Block.sand;
        return b.blockIndexInTexture;
    }
}
