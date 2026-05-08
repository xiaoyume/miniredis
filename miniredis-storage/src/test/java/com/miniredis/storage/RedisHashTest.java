package com.miniredis.storage;

import com.miniredis.storage.data.RedisHash;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RedisHashTest {

    @Test
    void testPutAndGet() {
        RedisHash hash = new RedisHash();
        hash.put("name", "alice");
        hash.put("age", "30");

        assertEquals("alice", hash.get("name"));
        assertEquals("30", hash.get("age"));
        assertNull(hash.get("missing"));
        assertEquals(2, hash.size());
    }

    @Test
    void testRemove() {
        RedisHash hash = new RedisHash();
        hash.put("name", "alice");
        assertTrue(hash.remove("name"));
        assertFalse(hash.remove("name"));
        assertNull(hash.get("name"));
        assertEquals(0, hash.size());
    }

    @Test
    void testContainsField() {
        RedisHash hash = new RedisHash();
        assertFalse(hash.containsField("name"));
        hash.put("name", "alice");
        assertTrue(hash.containsField("name"));
    }

    @Test
    void testFields() {
        RedisHash hash = new RedisHash();
        hash.put("a", "1");
        hash.put("b", "2");
        hash.put("c", "3");

        Set<String> fields = hash.fields();
        assertEquals(3, fields.size());
        assertTrue(fields.contains("a"));
        assertTrue(fields.contains("b"));
        assertTrue(fields.contains("c"));
    }

    @Test
    void testFieldValues() {
        RedisHash hash = new RedisHash();
        hash.put("name", "alice");
        hash.put("age", "30");

        List<String> fv = hash.fieldValues();
        assertEquals(4, fv.size());
        // 顺序是 name, alice, age, 30
        assertTrue(fv.contains("name"));
        assertTrue(fv.contains("alice"));
        assertTrue(fv.contains("age"));
        assertTrue(fv.contains("30"));
    }

    @Test
    void testOverwrite() {
        RedisHash hash = new RedisHash();
        hash.put("name", "alice");
        hash.put("name", "bob");
        assertEquals("bob", hash.get("name"));
        assertEquals(1, hash.size());
    }

    @Test
    void testEmpty() {
        RedisHash hash = new RedisHash();
        assertEquals(0, hash.size());
        assertTrue(hash.isEmpty());
        assertNull(hash.get("any"));
    }
}
