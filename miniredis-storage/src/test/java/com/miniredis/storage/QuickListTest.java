package com.miniredis.storage;

import com.miniredis.storage.data.QuickList;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuickListTest {

    @Test
    void testPushAndPop() {
        QuickList ql = new QuickList();
        ql.lpush("c");
        ql.lpush("b");
        ql.lpush("a");

        assertEquals(3, ql.size());
        assertEquals("a", ql.lpop());
        assertEquals("b", ql.lpop());
        assertEquals("c", ql.lpop());
        assertEquals(0, ql.size());
    }

    @Test
    void testRPushAndRPop() {
        QuickList ql = new QuickList();
        ql.rpush("a");
        ql.rpush("b");
        ql.rpush("c");

        assertEquals(3, ql.size());
        assertEquals("c", ql.rpop());
        assertEquals("b", ql.rpop());
        assertEquals("a", ql.rpop());
    }

    @Test
    void testGet() {
        QuickList ql = new QuickList();
        ql.rpush("a");
        ql.rpush("b");
        ql.rpush("c");

        assertEquals("a", ql.get(0));
        assertEquals("b", ql.get(1));
        assertEquals("c", ql.get(2));
        assertNull(ql.get(3));
        assertNull(ql.get(-1));
    }

    @Test
    void testRange() {
        QuickList ql = new QuickList();
        ql.rpush("a");
        ql.rpush("b");
        ql.rpush("c");
        ql.rpush("d");

        List<String> range = ql.range(1, 3);
        assertEquals(3, range.size());
        assertEquals("b", range.get(0));
        assertEquals("c", range.get(1));
        assertEquals("d", range.get(2));
    }

    @Test
    void testRangeWithNegative() {
        QuickList ql = new QuickList();
        ql.rpush("a");
        ql.rpush("b");
        ql.rpush("c");

        List<String> range = ql.range(0, -1); // -1表示最后一个
        assertEquals(3, range.size());
    }

    @Test
    void testEmpty() {
        QuickList ql = new QuickList();
        assertEquals(0, ql.size());
        assertNull(ql.lpop());
        assertNull(ql.rpop());
        assertNull(ql.get(0));
        assertTrue(ql.range(0, -1).isEmpty());
    }
}
