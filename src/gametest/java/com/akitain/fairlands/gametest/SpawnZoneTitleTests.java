package com.akitain.fairlands.gametest;

import com.akitain.fairlands.rule.FairlandsGameRules;
import com.akitain.fairlands.spawn.SpawnZoneTitles;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Objects;

import static com.akitain.fairlands.gametest.TestPlayers.join;
import static com.akitain.fairlands.gametest.TestPlayers.leave;
import static com.akitain.fairlands.gametest.TestPlayers.moveFromSpawn;

public final class SpawnZoneTitleTests {
    private static final String ENTERED = "message.fairlands.spawn_zone.entered.";
    private static final String LEFT = "message.fairlands.spawn_zone.left.";

    @GameTest
    public void crossingTheEdgeShowsOneTitleEachWay(GameTestHelper h) {
        ServerPlayer p = join(h);
        assertTitle(h, p, 100, null, "joining inside");
        assertTitle(h, p, 699, null, "still inside");
        assertTitle(h, p, 702, LEFT + "pvp_and_explosions", "leaving");
        assertTitle(h, p, 2000, null, "already outside");
        assertTitle(h, p, 698, null, "within the edge margin");
        assertTitle(h, p, 690, ENTERED + "pvp_and_explosions", "entering");
        leave(p);
        h.succeed();
    }

    @GameTest
    public void titlesFollowTheServerRules(GameTestHelper h) {
        ServerPlayer p = join(h);
        assertTitle(h, p, 100, null, "joining inside");
        withRule(p, FairlandsGameRules.SPAWN_PROTECTION_PVP, false, () -> assertTitle(h, p, 800, LEFT + "explosions", "PvP protection off"));
        withRule(p, FairlandsGameRules.SPAWN_PROTECTION_EXPLOSIONS, false, () -> assertTitle(h, p, 100, ENTERED + "pvp", "explosion protection off"));
        withRule(p, GameRules.PVP, false, () -> assertTitle(h, p, 800, LEFT + "explosions", "PvP disabled on the whole server"));
        withRule(p, FairlandsGameRules.SPAWN_PROTECTION_RADIUS, 1000, () -> assertTitle(h, p, 900, ENTERED + "pvp_and_explosions", "larger radius"));
        withRule(p, FairlandsGameRules.SPAWN_ZONE_TITLES, false, () -> assertTitle(h, p, 2000, null, "titles off"));
        assertTitle(h, p, 100, null, "no stale title after turning titles back on");
        withRule(p, FairlandsGameRules.SPAWN_PROTECTION, false, () -> assertTitle(h, p, 2000, null, "protection off"));
        leave(p);
        h.succeed();
    }

    @GameTest
    public void fleeingIntoSpawnIsNotAnnouncedDuringCombat(GameTestHelper h) {
        ServerPlayer attacker = join(h);
        ServerPlayer p = join(h);
        moveFromSpawn(attacker, 801);
        assertTitle(h, p, 800, null, "joining outside");
        p.hurtServer(p.level(), p.damageSources().playerAttack(attacker), 1);
        assertTitle(h, p, 100, null, "running into spawn while in combat");
        leave(attacker);
        leave(p);
        h.succeed();
    }

    private static void assertTitle(GameTestHelper h, ServerPlayer p, int distance, String expected, String situation) {
        moveFromSpawn(p, distance);
        Component shown = SpawnZoneTitles.update(p);
        String key = shown != null && shown.getContents() instanceof TranslatableContents text ? text.getKey() : null;
        h.assertTrue(Objects.equals(key, expected), situation + ": expected " + expected + ", got " + key);
    }

    private static <T> void withRule(ServerPlayer p, GameRule<T> rule, T value, Runnable check) {
        GameRules rules = p.level().getGameRules();
        T before = rules.get(rule);
        rules.set(rule, value, p.level().getServer());
        try {
            check.run();
        } finally {
            rules.set(rule, before, p.level().getServer());
        }
    }
}
