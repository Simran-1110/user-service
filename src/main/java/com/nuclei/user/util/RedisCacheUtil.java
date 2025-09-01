package com.nuclei.user.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Component
public class RedisCacheUtil {

    private static final Logger logger = LoggerFactory.getLogger(RedisCacheUtil.class);

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheUtil(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Value("${redis.cache.key-prefix.user}")
    private String userKeyPrefix;

    @Value("${redis.cache.key-prefix.user-list}")
    private String userListKeyPrefix;

    @Value("${redis.cache.key-prefix.address}")
    private String addressKeyPrefix;

    @Value("${redis.cache.key-prefix.address-list}")
    private String addressListKeyPrefix;

    @Value("${redis.cache.ttl.user}")
    private long userCacheTtl;

    @Value("${redis.cache.ttl.user-list}")
    private long userListCacheTtl;

    @Value("${redis.cache.ttl.address}")
    private long addressCacheTtl;

    @Value("${redis.cache.ttl.address-list}")
    private long addressListCacheTtl;

    /**
     * Cache a user object using Redis Hash operations
     */
    public void cacheUser(String userId, Map<String, Object> userData) {
        try {
            String key = userKeyPrefix + userId;
            redisTemplate.opsForHash().putAll(key, userData);
            redisTemplate.expire(key, userCacheTtl, TimeUnit.SECONDS);
            logger.debug("Cached user with key: {}", key);
        } catch (Exception e) {
            logger.error("Error caching user with userId: {}", userId, e);
        }
    }

    /**
     * Cache a user list using Redis Hash operations
     */
    public void cacheUserList(String cacheKey, Map<String, Object> userListData) {
        try {
            String key = userListKeyPrefix + cacheKey;
            redisTemplate.opsForHash().putAll(key, userListData);
            redisTemplate.expire(key, userListCacheTtl, TimeUnit.SECONDS);
            logger.debug("Cached user list with key: {}", key);
        } catch (Exception e) {
            logger.error("Error caching user list with key: {}", cacheKey, e);
        }
    }

    /**
     * Cache an address object using Redis Hash operations
     */
    public void cacheAddress(String addressId, Map<String, Object> addressData) {
        try {
            String key = addressKeyPrefix + addressId;
            redisTemplate.opsForHash().putAll(key, addressData);
            redisTemplate.expire(key, addressCacheTtl, TimeUnit.SECONDS);
            logger.debug("Cached address with key: {}", key);
        } catch (Exception e) {
            logger.error("Error caching address with addressId: {}", addressId, e);
        }
    }

    /**
     * Cache an address list using Redis Hash operations
     */
    public void cacheAddressList(String cacheKey, Map<String, Object> addressListData) {
        try {
            String key = addressListKeyPrefix + cacheKey;
            redisTemplate.opsForHash().putAll(key, addressListData);
            redisTemplate.expire(key, addressListCacheTtl, TimeUnit.SECONDS);
            logger.debug("Cached address list with key: {}", key);
        } catch (Exception e) {
            logger.error("Error caching address list with key: {}", cacheKey, e);
        }
    }

    /**
     * Get a cached user as Map
     */
    public Map<Object, Object> getCachedUser(String userId) {
        try {
            String key = userKeyPrefix + userId;
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(key);
            if (cached != null && !cached.isEmpty()) {
                return cached;
            }
            return null;
        } catch (Exception e) {
            logger.error("Error retrieving cached user with userId: {}", userId, e);
            return null;
        }
    }

    /**
     * Get a cached user list as Map
     */
    public Map<Object, Object> getCachedUserList(String cacheKey) {
        try {
            String key = userListKeyPrefix + cacheKey;
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(key);
            if (cached != null && !cached.isEmpty()) {
                return cached;
            }
            return null;
        } catch (Exception e) {
            logger.error("Error retrieving cached user list with key: {}", cacheKey, e);
            return null;
        }
    }

    /**
     * Get a cached address as Map
     */
    public Map<Object, Object> getCachedAddress(String addressId) {
        try {
            String key = addressKeyPrefix + addressId;
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(key);
            if (cached != null && !cached.isEmpty()) {
                return cached;
            }
            return null;
        } catch (Exception e) {
            logger.error("Error retrieving cached address with addressId: {}", addressId, e);
            return null;
        }
    }

    /**
     * Get a cached address list as Map
     */
    public Map<Object, Object> getCachedAddressList(String cacheKey) {
        try {
            String key = addressListKeyPrefix + cacheKey;
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(key);
            if (cached != null && !cached.isEmpty()) {
                return cached;
            }
            return null;
        } catch (Exception e) {
            logger.error("Error retrieving cached address list with key: {}", cacheKey, e);
            return null;
        }
    }

    /**
     * Invalidate user cache
     */
    public void invalidateUserCache(String userId) {
        try {
            String key = userKeyPrefix + userId;
            redisTemplate.delete(key);
            logger.debug("Invalidated user cache with key: {}", key);
        } catch (Exception e) {
            logger.error("Error invalidating user cache with userId: {}", userId, e);
        }
    }

    /**
     * Invalidate all user list caches
     */
    public void invalidateAllUserListCaches() {
        try {
            Set<String> keys = redisTemplate.keys(userListKeyPrefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.debug("Invalidated {} user list caches", keys.size());
            }
        } catch (Exception e) {
            logger.error("Error invalidating all user list caches", e);
        }
    }

    /**
     * Invalidate address cache
     */
    public void invalidateAddressCache(String addressId) {
        try {
            String key = addressKeyPrefix + addressId;
            redisTemplate.delete(key);
            logger.debug("Invalidated address cache with key: {}", key);
        } catch (Exception e) {
            logger.error("Error invalidating address cache with addressId: {}", addressId, e);
        }
    }

    /**
     * Invalidate all address list caches for a specific user
     */
    public void invalidateAddressListCachesForUser(String userId) {
        try {
            String pattern = addressListKeyPrefix + "*" + userId + "*";
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.debug("Invalidated {} address list caches for user: {}", keys.size(), userId);
            }
        } catch (Exception e) {
            logger.error("Error invalidating address list caches for user: {}", userId, e);
        }
    }

    /**
     * Invalidate all caches for a specific user
     */
    public void invalidateAllCachesForUser(String userId) {
        try {
            invalidateUserCache(userId);
            invalidateAllUserListCaches();
            invalidateAddressListCachesForUser(userId);
            logger.debug("Invalidated all caches for user: {}", userId);
        } catch (Exception e) {
            logger.error("Error invalidating all caches for user: {}", userId, e);
        }
    }

    /**
     * Clear all caches
     */
    public void clearAllCaches() {
        try {
            Set<String> keys = redisTemplate.keys("*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.info("Cleared {} caches", keys.size());
            }
        } catch (Exception e) {
            logger.error("Error clearing all caches", e);
        }
    }

    /**
     * Check if cache exists
     */
    public boolean cacheExists(String key) {
        try {
            return redisTemplate.hasKey(key);
        } catch (Exception e) {
            logger.error("Error checking cache existence for key: {}", key, e);
            return false;
        }
    }

    /**
     * Get cache statistics
     */
    public long getCacheSize() {
        try {
            Set<String> keys = redisTemplate.keys("*");
            return keys != null ? keys.size() : 0;
        } catch (Exception e) {
            logger.error("Error getting cache size", e);
            return 0;
        }
    }

    /**
     * Refresh cache TTL for a key
     */
    public void refreshCacheTtl(String key, long ttlSeconds) {
        try {
            redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
            logger.debug("Refreshed TTL for key: {} with {} seconds", key, ttlSeconds);
        } catch (Exception e) {
            logger.error("Error refreshing TTL for key: {}", key, e);
        }
    }
}
