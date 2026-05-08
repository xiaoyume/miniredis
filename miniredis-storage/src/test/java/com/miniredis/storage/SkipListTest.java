package com.miniredis.storage;

import com.miniredis.storage.data.SkipList;
import com.miniredis.storage.data.SkipListNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkipListTest {

    @Test
    void testInsertAndGetRank() {
        SkipList sl = new SkipList();
        sl.insert(1.0, "a");
        sl.insert(2.0, "b");
        sl.insert(3.0, "c");

        assertEquals(0, sl.getRank(1.0, "a"));
        assertEquals(1, sl.getRank(2.0, "b"));
        assertEquals(2, sl.getRank(3.0, "c"));
        assertEquals(3, sl.getLength());
    }

    @Test
    void testFind() {
        SkipList sl = new SkipList();
        sl.insert(1.0, "a");
        sl.insert(2.0, "b");

        SkipListNode node = sl.find(2.0, "b");
        assertNotNull(node);
        assertEquals("b", node.getMember());
        assertEquals(2.0, node.getScore());

        assertNull(sl.find(5.0, "z"));
    }

    @Test
    void testDelete() {
        SkipList sl = new SkipList();
        sl.insert(1.0, "a");
        sl.insert(2.0, "b");
        sl.insert(3.0, "c");

        sl.delete(2.0, "b");
        assertEquals(2, sl.getLength());
        assertNull(sl.find(2.0, "b"));
        assertEquals(1, sl.getRank(3.0, "c")); // c的排名变为1
    }

    @Test
    void testGetNodeByRank() {
        SkipList sl = new SkipList();
        sl.insert(10.0, "a");
        sl.insert(20.0, "b");
        sl.insert(30.0, "c");

        SkipListNode node0 = sl.getNodeByRank(0);
        assertNotNull(node0);
        assertEquals("a", node0.getMember());

        SkipListNode node2 = sl.getNodeByRank(2);
        assertNotNull(node2);
        assertEquals("c", node2.getMember());
    }

    @Test
    void testFirstAndLast() {
        SkipList sl = new SkipList();
        assertNull(sl.first());
        assertNull(sl.last());

        sl.insert(1.0, "a");
        sl.insert(3.0, "c");
        sl.insert(2.0, "b");

        assertEquals("a", sl.first().getMember());
        assertEquals("c", sl.last().getMember());
    }

    @Test
    void testSameScoreOrdering() {
        SkipList sl = new SkipList();
        sl.insert(1.0, "b");
        sl.insert(1.0, "a");
        sl.insert(1.0, "c");

        // 相同分数按member字典序排列
        assertEquals("a", sl.getNodeByRank(0).getMember());
        assertEquals("b", sl.getNodeByRank(1).getMember());
        assertEquals("c", sl.getNodeByRank(2).getMember());
    }

    @Test
    void testLargeInsert() {
        SkipList sl = new SkipList();
        for (int i = 0; i < 1000; i++) {
            sl.insert(i, "member" + i);
        }
        assertEquals(1000, sl.getLength());
        assertEquals(0, sl.getRank(0, "member0"));
        assertEquals(999, sl.getRank(999, "member999"));
    }
}
