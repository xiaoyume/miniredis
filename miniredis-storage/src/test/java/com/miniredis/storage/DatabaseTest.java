package com.miniredis.storage;

import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import com.miniredis.storage.expire.ExpireManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    private Database db;

    @BeforeEach
    void setUp() {
        ExpireManager expireManager = new ExpireManager();
        db = new Database(0, expireManager);
        expireManager.start(db);
    }

    @Test
    void testPutAndGet() {
        RedisObject obj = new RedisObject(RedisObject.ObjectType.STRING, "hello");
        db.put("key1", obj);

        RedisObject got = db.get("key1");
        assertNotNull(got);
        assertEquals("hello", got.getData());
    }

    @Test
    void testDelete() {
        db.put("key1", new RedisObject(RedisObject.ObjectType.STRING, "v1"));
        assertTrue(db.delete("key1"));
        assertNull(db.get("key1"));
        assertFalse(db.delete("key1")); // 删除不存在的key
    }

    @Test
    void testExists() {
        assertFalse(db.exists("key1"));
        db.put("key1", new RedisObject(RedisObject.ObjectType.STRING, "v1"));
        assertTrue(db.exists("key1"));
    }

    @Test
    void testKeys() {
        db.put("name", new RedisObject(RedisObject.ObjectType.STRING, "mini"));
        db.put("age", new RedisObject(RedisObject.ObjectType.STRING, "10"));
        db.put("city", new RedisObject(RedisObject.ObjectType.STRING, "shanghai"));

        Set<String> allKeys = db.keys("*");
        assertEquals(3, allKeys.size());
        assertTrue(allKeys.contains("name"));
        assertTrue(allKeys.contains("age"));
        assertTrue(allKeys.contains("city"));
    }

    @Test
    void testSize() {
        assertEquals(0, db.size());
        db.put("k1", new RedisObject(RedisObject.ObjectType.STRING, "v1"));
        db.put("k2", new RedisObject(RedisObject.ObjectType.STRING, "v2"));
        assertEquals(2, db.size());
    }

    @Test
    void testFlush() {
        db.put("k1", new RedisObject(RedisObject.ObjectType.STRING, "v1"));
        db.put("k2", new RedisObject(RedisObject.ObjectType.STRING, "v2"));
        db.flush();
        assertEquals(0, db.size());
    }
}
