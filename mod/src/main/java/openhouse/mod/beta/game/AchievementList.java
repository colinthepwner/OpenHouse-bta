package openhouse.mod.beta.game;

import net.minecraft.core.achievement.Achievement;
import net.minecraft.core.achievement.Achievements;

import java.util.List;

public class AchievementList {
    public static int minDisplayColumn = -1, minDisplayRow = -5, maxDisplayColumn = 8, maxDisplayRow = 6;
    public static List achievementList = Achievements.achievementList;
    public static Achievement openInventory = Achievements.OPEN_INVENTORY, mineWood = Achievements.MINE_WOOD, buildWorkBench = Achievements.BUILD_WORKBENCH,
        buildPickaxe = Achievements.BUILD_PICKAXE, buildFurnace = Achievements.BUILD_FURNACE, acquireIron = Achievements.ACQUIRE_IRON, buildHoe = Achievements.BUILD_HOE,
        makeBread = Achievements.MAKE_BREAD, bakeCake = Achievements.BAKE_CAKE, buildBetterPickaxe = Achievements.BUILD_BETTER_PICKAXE, cookFish = Achievements.COOK_FISH,
        onARail = Achievements.ON_A_RAIL, buildSword = Achievements.BUILD_SWORD, killEnemy = Achievements.KILL_ENEMY, killCow = Achievements.KILL_COW, flyPig = Achievements.FLY_PIG;
    public static void method_84() { }
}
