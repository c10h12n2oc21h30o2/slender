package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GroupVoteTest {
    private final List<GroupBonus> two = List.of(GroupBonus.EXTRA_CHEST, GroupBonus.KIT_CHARGE);

    @Test
    void optionsAreTwoDistinct() {
        Random r = new Random(1);
        for (int i = 0; i < 100; i++) {
            List<GroupBonus> o = GroupVote.options(r);
            assertEquals(2, o.size());
            assertNotEquals(o.get(0), o.get(1));
        }
    }

    @Test
    void mostVotesWins() {
        GroupVote v = new GroupVote(this.two);
        assertTrue(v.vote(UUID.randomUUID(), 1));
        assertTrue(v.vote(UUID.randomUUID(), 1));
        assertTrue(v.vote(UUID.randomUUID(), 0));
        assertEquals(GroupBonus.KIT_CHARGE, v.winner(new Random(1)));
    }

    @Test
    void tieOrNoVotesIsRandomBetweenThem() {
        Random r = new Random(9);
        Set<GroupBonus> tie = EnumSet.noneOf(GroupBonus.class);
        Set<GroupBonus> none = EnumSet.noneOf(GroupBonus.class);
        for (int i = 0; i < 200; i++) {
            GroupVote v = new GroupVote(this.two);
            v.vote(UUID.randomUUID(), 0);
            v.vote(UUID.randomUUID(), 1);
            tie.add(v.winner(r));
            none.add(new GroupVote(this.two).winner(r));
        }
        assertEquals(EnumSet.copyOf(this.two), tie);
        assertEquals(EnumSet.copyOf(this.two), none);
    }

    @Test
    void oneVoteEachAndValidOption() {
        GroupVote v = new GroupVote(this.two);
        UUID a = UUID.randomUUID();
        assertTrue(v.vote(a, 0));
        assertFalse(v.vote(a, 1));
        assertFalse(v.vote(UUID.randomUUID(), 5));
        assertTrue(v.voted(a));
    }
}
