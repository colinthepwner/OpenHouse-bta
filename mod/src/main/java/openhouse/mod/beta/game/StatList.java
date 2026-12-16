package openhouse.mod.beta.game;

import net.minecraft.core.achievement.stat.Stat;
import net.minecraft.core.item.Item;
import openhouse.mod.beta.Beta;

import java.util.ArrayList;
import java.util.List;

public class StatList {
    public static List field_815 = net.minecraft.core.achievement.stat.StatList.registeredStats, field_816 = net.minecraft.core.achievement.stat.StatList.basicStats;
    public static List field_817 = net.minecraft.core.achievement.stat.StatList.usedItemStats, field_818 = new ArrayList<>();
    public static Stat startGameStat = net.minecraft.core.achievement.stat.StatList.startGameStat, createWorldStat = net.minecraft.core.achievement.stat.StatList.createWorldStat,
        loadWorldStat = net.minecraft.core.achievement.stat.StatList.loadWorldStat, joinMultiplayerStat = net.minecraft.core.achievement.stat.StatList.joinMultiplayerStat,
        leaveGameStat = net.minecraft.core.achievement.stat.StatList.leaveGameStat, minutesPlayedStat = net.minecraft.core.achievement.stat.StatList.minutesPlayedStat,
        distanceWalkedStat = net.minecraft.core.achievement.stat.StatList.distanceWalkedStat, distanceSwumStat = net.minecraft.core.achievement.stat.StatList.distanceSwumStat,
        distanceFallenStat = net.minecraft.core.achievement.stat.StatList.distanceFallenStat, distanceClimbedStat = net.minecraft.core.achievement.stat.StatList.distanceClimbedStat,
        distanceFlownStat = net.minecraft.core.achievement.stat.StatList.distanceFlownStat, distanceDoveStat = net.minecraft.core.achievement.stat.StatList.distanceDoveStat,
        distanceByMinecartStat = net.minecraft.core.achievement.stat.StatList.distanceByMinecartStat, distanceByBoatStat = net.minecraft.core.achievement.stat.StatList.distanceByBoatStat,
        distanceByPigStat = net.minecraft.core.achievement.stat.StatList.distanceByPigStat, jumpStat = net.minecraft.core.achievement.stat.StatList.jumpStat,
        dropStat = net.minecraft.core.achievement.stat.StatList.dropStat, damageDealtStat = net.minecraft.core.achievement.stat.StatList.damageDealtStat,
        damageTakenStat = net.minecraft.core.achievement.stat.StatList.damageTakenStat, deathsStat = net.minecraft.core.achievement.stat.StatList.deathsStat,
        mobKillsStat = net.minecraft.core.achievement.stat.StatList.mobKillsStat, playerKillsStat = net.minecraft.core.achievement.stat.StatList.playerKillsStat,
        fishCaughtStat = net.minecraft.core.achievement.stat.StatList.fishCaughtStat;

    public static Stat[] mineBlockStatArray = new Stat[Beta.NB], field_809 = new Stat[32000], field_810 = new Stat[32000], field_811 = new Stat[32000];

    public static void fill() {
        for (int id = 1; id < 32000; id++) {
            int t = id < Beta.NB ? Beta.to_bta(id, 0) : Beta.item_to_bta(id);
            if (t <= 0 || t >= Item.itemsList.length) continue;
            Item it = Item.itemsList[t];
            if (it == null) continue;
            if (id < Beta.NB) mineBlockStatArray[id] = made(it, "stat_mined", "stat.mineBlock");
            field_809[id] = it.getStat("stat_crafted");
            field_810[id] = made(it, "stat_used", "stat.useItem");
            field_811[id] = it.getStat("stat_broken");
        }
    }

    private static Stat made(Item it, String k, String lang) {
        Stat s = it.getStat(k);
        try { return s != null ? s : it.createStat(k, lang); } catch (RuntimeException e) { return null; }
    }
    public static Stat method_757(int id) {
        for (Object s : field_815) if (openhouse.mod.beta.SStat.get_statId((Stat) s) == id) return (Stat) s;
        return null;
    }
    public static void method_748() { }
    public static void method_753() { }
    public static void method_755() { }
    public static void method_756() { }
}
