package com.miniredis.storage;

import com.miniredis.storage.data.RedisZSet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RedisZSetTest {

    @Test
    void testAddAndGetScore() {
        RedisZSet zset = new RedisZSet();
        assertEquals(1, zset.add(1.0, "alice"));
        assertEquals(1, zset.add(2.0, "bob"));
        assertEquals(0, zset.add(99.0, "alice")); // 更新分数

        assertEquals(99.0, zset.getScore("alice"));
        assertEquals(2.0, zset.getScore("bob"));
        assertNull(zset.getScore("unknown"));
    }

    @Test
    void testRank() {
        RedisZSet zset = new RedisZSet();
        zset.add(1.0, "a");
        zset.add(2.0, "b");
        zset.add(3.0, "c");

        assertEquals(0, zset.getRank("a"));
        assertEquals(1, zset.getRank("b"));
        assertEquals(2, zset.getRank("c"));
        assertEquals(-1, zset.getRank("unknown"));
    }

    @Test
    void testRange() {
        RedisZSet zset = new RedisZSet();
        zset.add(1.0, "a");
        zset.add(2.0, "b");
        zset.add(3.0, "c");
        zset.add(4.0, "d");

        List<String> range = zset.range(1, 3);
        assertEquals(3, range.size());
        assertEquals("b", range.get(0));
        assertEquals("c", range.get(1));
        assertEquals("d", range.get(2));
    }

    @Test
    void testRangeNegative() {
        RedisZSet zset = new RedisZSet();
        zset.add(1.0, "a");
        zset.add(2.0, "b");
        zset.add(3.0, "c");

        List<String> range = zset.range(-2, -1);
        assertEquals(2, range.size());
        assertEquals("b", range.get(0));
        assertEquals("c", range.get(1));
    }

    @Test
    void testRemove() {
        RedisZSet zset = new RedisZSet();
        zset.add(1.0, "a");
        zset.add(2.0, "b");

        assertEquals(1, zset.remove("a"));
        assertEquals(0, zset.remove("a"));
        assertEquals(1, zset.size());
        assertNull(zset.getScore("a"));
    }

    @Test
    void testSize() {
        RedisZSet zset = new RedisZSet();
        assertEquals(0, zset.size());
        zset.add(1.0, "a");
        zset.add(2.0, "b");
        assertEquals(2, zset.size());
    }
}
