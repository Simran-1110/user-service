package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.Address;
import com.nuclei.user.util.RedisCacheUtil;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.service.ICacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CacheServiceImpl implements ICacheService {

    private static final Logger logger = LoggerFactory.getLogger(CacheServiceImpl.class);

    @Autowired
    private RedisCacheUtil redisCacheUtil;

    @Autowired
    private UserProtoMapper mapper;

    @Value("${spring.cache.type}")
    private String cacheType;

    @Value("${spring.cache.redis.use-key-prefix:true}")
    private boolean useKeyPrefix;

    @Override
    public User getCachedUser(String userId) {
        logger.debug("Attempting to get cached user for userId: {}", userId);
        try {
            // Get cached user map
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> cachedUserMap = redisCacheUtil.getCachedUser(userId, java.util.Map.class);
            if (cachedUserMap != null) {
                logger.debug("Cache hit for user with userId: {}", userId);
                try {
                    // Convert map back to proto
                    User cachedUser = convertMapToUser(cachedUserMap);
                    if (cachedUser != null && cachedUser.getUserId() != null && !cachedUser.getUserId().isEmpty()) {
                        logger.debug("Successfully retrieved cached user for userId: {}", userId);
                        return cachedUser;
                    } else {
                        logger.warn("Cached user has invalid data for userId: {} - removing from cache", userId);
                        redisCacheUtil.invalidateUserCache(userId);
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached user map for userId: {} - removing from cache", userId, conversionEx);
                    redisCacheUtil.invalidateUserCache(userId);
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached user for userId: {} - falling back to database", userId, e);
            // Remove invalid cache entry and continue without caching
            try {
                redisCacheUtil.invalidateUserCache(userId);
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for userId: {}", userId, cleanupEx);
            }
        }
        logger.debug("Cache miss for user with userId: {}", userId);
        return null;
    }

    /**
     * Convert cached map back to User proto
     */
    private User convertMapToUser(java.util.Map<String, Object> userMap) {
        try {
            User.Builder builder = User.newBuilder();
            
            if (userMap.get("userId") != null) {
                builder.setUserId(userMap.get("userId").toString());
            }
            if (userMap.get("fullName") != null) {
                builder.setFullName(userMap.get("fullName").toString());
            }
            if (userMap.get("email") != null) {
                builder.setEmail(userMap.get("email").toString());
            }
            if (userMap.get("phone") != null) {
                builder.setPhone(userMap.get("phone").toString());
            }
            if (userMap.get("gender") != null) {
                try {
                    builder.setGender(com.nuclei.user.v1.messages.Gender.valueOf(userMap.get("gender").toString()));
                } catch (IllegalArgumentException e) {
                    builder.setGender(com.nuclei.user.v1.messages.Gender.DUMMY_GENDER);
                }
            }
            if (userMap.get("role") != null) {
                try {
                    builder.setRole(com.nuclei.user.v1.messages.UserRole.valueOf(userMap.get("role").toString()));
                } catch (IllegalArgumentException e) {
                    builder.setRole(com.nuclei.user.v1.messages.UserRole.DUMMY_USER_ROLE);
                }
            }
            
            return builder.build();
        } catch (Exception e) {
            logger.error("Error converting map to user proto", e);
            return null;
        }
    }

    @Override
    public void cacheUser(String userId, User user) {
        if (user != null) {
            logger.debug("Caching user for userId: {}", userId);
            try {
                // Convert proto to simple map for caching to avoid serialization issues
                java.util.Map<String, Object> userMap = convertUserToMap(user);
                redisCacheUtil.cacheUser(userId, userMap);
                logger.debug("Successfully cached user for userId: {}", userId);
            } catch (Exception e) {
                logger.error("Error caching user for userId: {} - caching disabled for this user", userId, e);
                // Don't throw exception - just log and continue without caching
            }
        }
    }

    /**
     * Convert User proto to simple map for caching
     */
    private java.util.Map<String, Object> convertUserToMap(User user) {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("userId", user.getUserId());
        map.put("fullName", user.getFullName());
        map.put("email", user.getEmail());
        map.put("phone", user.getPhone());
        map.put("gender", user.getGender() != null ? user.getGender().name() : null);
        map.put("role", user.getRole() != null ? user.getRole().name() : null);
        // Don't cache addresses to avoid complexity
        return map;
    }

    @Override
    public void invalidateUserCache(String userId) {
        logger.debug("Invalidating user cache for userId: {}", userId);
        redisCacheUtil.invalidateUserCache(userId);
    }

    @Override
    public void invalidateAllUserCaches() {
        logger.debug("Invalidating all user caches");
        redisCacheUtil.invalidateAllUserListCaches();
    }

    @Override
    public Page<User> getCachedUserList(String cacheKey, int page, int size, String role) {
        String fullCacheKey = buildUserListCacheKey(page, size, role);
        logger.debug("Attempting to get cached user list for key: {}", fullCacheKey);
        
        try {
            // Get cached user maps
            @SuppressWarnings("unchecked")
            java.util.List<java.util.Map<String, Object>> cachedUserMaps = redisCacheUtil.getCachedUserList(fullCacheKey, java.util.List.class);
            if (cachedUserMaps != null && !cachedUserMaps.isEmpty()) {
                logger.debug("Cache hit for user list with key: {}", fullCacheKey);
                try {
                    // Convert maps back to proto objects
                    java.util.List<User> userList = cachedUserMaps.stream()
                        .map(this::convertMapToUser)
                        .filter(user -> user != null && user.getUserId() != null)
                        .collect(java.util.stream.Collectors.toList());
                    
                    if (!userList.isEmpty()) {
                        // Create a simple page with the cached data
                        org.springframework.data.domain.PageRequest pageRequest = org.springframework.data.domain.PageRequest.of(page, size);
                        Page<User> result = new org.springframework.data.domain.PageImpl<>(userList, pageRequest, userList.size());
                        logger.debug("Successfully reconstructed user list page for key: {}", fullCacheKey);
                        return result;
                    } else {
                        logger.warn("Failed to convert cached user maps for key: {} - removing from cache", fullCacheKey);
                        redisCacheUtil.invalidateAllUserListCaches();
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached user maps for key: {} - removing from cache", fullCacheKey, conversionEx);
                    redisCacheUtil.invalidateAllUserListCaches();
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached user list for key: {} - falling back to database", fullCacheKey, e);
            // Remove invalid cache entry and continue without caching
            try {
                redisCacheUtil.invalidateAllUserListCaches();
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for key: {}", fullCacheKey, cleanupEx);
            }
        }
        
        logger.debug("Cache miss for user list with key: {}", fullCacheKey);
        return null;
    }

    @Override
    public void cacheUserList(String cacheKey, Page<User> userList) {
        if (userList != null && !userList.getContent().isEmpty()) {
            String fullCacheKey = buildUserListCacheKey(userList.getNumber(), userList.getSize(), null);
            logger.debug("Caching user list with key: {}", fullCacheKey);
            try {
                // Cache only the user content as a simple list to avoid PageImpl issues
                java.util.List<java.util.Map<String, Object>> userMaps = userList.getContent().stream()
                    .map(this::convertUserToMap)
                    .collect(java.util.stream.Collectors.toList());
                
                redisCacheUtil.cacheUserList(fullCacheKey, userMaps);
                logger.debug("Successfully cached user list with key: {}", fullCacheKey);
            } catch (Exception e) {
                logger.error("Error caching user list with key: {} - caching disabled", fullCacheKey, e);
                // Don't throw exception - just log and continue without caching
            }
        }
    }

    @Override
    public void invalidateUserListCaches() {
        logger.debug("Invalidating all user list caches");
        redisCacheUtil.invalidateAllUserListCaches();
    }

    @Override
    public Address getCachedAddress(String addressId) {
        logger.debug("Attempting to get cached address for addressId: {}", addressId);
        try {
            // Get cached address map
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> cachedAddressMap = redisCacheUtil.getCachedAddress(addressId, java.util.Map.class);
            if (cachedAddressMap != null) {
                logger.debug("Cache hit for address with addressId: {}", addressId);
                try {
                    // Convert map back to proto
                    Address cachedAddress = convertMapToAddress(cachedAddressMap);
                    if (cachedAddress != null) {
                        logger.debug("Successfully retrieved cached address for addressId: {}", addressId);
                        return cachedAddress;
                    } else {
                        logger.warn("Cached address has invalid data for addressId: {} - removing from cache", addressId);
                        redisCacheUtil.invalidateAddressCache(addressId);
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached address map for addressId: {} - removing from cache", addressId, conversionEx);
                    redisCacheUtil.invalidateAddressCache(addressId);
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached address for addressId: {} - falling back to database", addressId, e);
            // Remove invalid cache entry and continue without caching
            try {
                redisCacheUtil.invalidateAddressCache(addressId);
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for addressId: {}", addressId, cleanupEx);
            }
        }
        logger.debug("Cache miss for address with addressId: {}", addressId);
        return null;
    }

    /**
     * Convert cached map back to Address proto
     */
    private Address convertMapToAddress(java.util.Map<String, Object> addressMap) {
        try {
            Address.Builder builder = Address.newBuilder();
            
            if (addressMap.get("street_line1") != null) {
                builder.setStreetLine1(addressMap.get("street_line1").toString());
            }
            if (addressMap.get("street_line2") != null) {
                builder.setStreetLine2(addressMap.get("street_line2").toString());
            }
            if (addressMap.get("city") != null) {
                builder.setCity(addressMap.get("city").toString());
            }
            if (addressMap.get("state") != null) {
                builder.setState(addressMap.get("state").toString());
            }
            if (addressMap.get("postal_code") != null) {
                builder.setPostalCode(addressMap.get("postal_code").toString());
            }
            if (addressMap.get("country") != null) {
                builder.setCountry(addressMap.get("country").toString());
            }
            
            return builder.build();
        } catch (Exception e) {
            logger.error("Error converting map to address proto", e);
            return null;
        }
    }

    @Override
    public void cacheAddress(String addressId, Address address) {
        if (address != null) {
            logger.debug("Caching address for addressId: {}", addressId);
            try {
                // Convert proto to simple map for caching to avoid serialization issues
                java.util.Map<String, Object> addressMap = convertAddressToMap(address);
                redisCacheUtil.cacheAddress(addressId, addressMap);
                logger.debug("Successfully cached address for addressId: {}", addressId);
            } catch (Exception e) {
                logger.error("Error caching address for addressId: {} - caching disabled for this address", addressId, e);
                // Don't throw exception - just log and continue without caching
            }
        }
    }

    /**
     * Convert Address proto to simple map for caching
     */
    private java.util.Map<String, Object> convertAddressToMap(Address address) {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("street_line1", address.getStreetLine1());
        map.put("street_line2", address.getStreetLine2());
        map.put("city", address.getCity());
        map.put("state", address.getState());
        map.put("postal_code", address.getPostalCode());
        map.put("country", address.getCountry());
        return map;
    }

    @Override
    public void invalidateAddressCache(String addressId) {
        logger.debug("Invalidating address cache for addressId: {}", addressId);
        redisCacheUtil.invalidateAddressCache(addressId);
    }

    @Override
    public void invalidateAllAddressCaches() {
        logger.debug("Invalidating all address caches");
        // This would clear all address caches
        // Implementation depends on specific requirements
    }

    @Override
    public java.util.List<Address> getCachedAddressList(String cacheKey) {
        logger.debug("Attempting to get cached address list for key: {}", cacheKey);
        try {
            // Get cached address maps
            @SuppressWarnings("unchecked")
            java.util.List<java.util.Map<String, Object>> cachedAddressMaps = redisCacheUtil.getCachedAddressList(cacheKey, java.util.List.class);
            if (cachedAddressMaps != null && !cachedAddressMaps.isEmpty()) {
                logger.debug("Cache hit for address list with key: {}", cacheKey);
                try {
                    // Convert maps back to proto objects
                    java.util.List<Address> addressList = cachedAddressMaps.stream()
                        .map(this::convertMapToAddress)
                        .filter(address -> address != null)
                        .collect(java.util.stream.Collectors.toList());
                    
                    if (!addressList.isEmpty()) {
                        logger.debug("Successfully retrieved cached address list for key: {}", cacheKey);
                        return addressList;
                    } else {
                        logger.warn("Failed to convert cached address maps for key: {} - removing from cache", cacheKey);
                        // Extract userId from cache key and invalidate user's address caches
                        String userId = extractUserIdFromAddressCacheKey(cacheKey);
                        if (userId != null) {
                            redisCacheUtil.invalidateAddressListCachesForUser(userId);
                        }
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached address maps for key: {} - removing from cache", cacheKey, conversionEx);
                    // Extract userId from cache key and invalidate user's address caches
                    String userId = extractUserIdFromAddressCacheKey(cacheKey);
                    if (userId != null) {
                        redisCacheUtil.invalidateAddressListCachesForUser(userId);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached address list for key: {} - falling back to database", cacheKey, e);
            // Extract userId from cache key and invalidate user's address caches
            try {
                String userId = extractUserIdFromAddressCacheKey(cacheKey);
                if (userId != null) {
                    redisCacheUtil.invalidateAddressListCachesForUser(userId);
                }
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for key: {}", cacheKey, cleanupEx);
            }
        }
        logger.debug("Cache miss for address list with key: {}", cacheKey);
        return null;
    }

    @Override
    public void cacheAddressList(String cacheKey, java.util.List<Address> addressList) {
        if (addressList != null && !addressList.isEmpty()) {
            logger.debug("Caching address list with key: {}", cacheKey);
            try {
                // Convert proto objects to simple maps for caching to avoid serialization issues
                java.util.List<java.util.Map<String, Object>> addressMaps = addressList.stream()
                    .map(this::convertAddressToMap)
                    .collect(java.util.stream.Collectors.toList());
                
                redisCacheUtil.cacheAddressList(cacheKey, addressMaps);
                logger.debug("Successfully cached address list with key: {}", cacheKey);
            } catch (Exception e) {
                logger.error("Error caching address list with key: {} - caching disabled", cacheKey, e);
                // Don't throw exception - just log and continue without caching
            }
        }
    }

    @Override
    public void invalidateAddressListCachesForUser(String userId) {
        logger.debug("Invalidating address list caches for user: {}", userId);
        // Implementation depends on specific requirements
    }

    @Override
    public void invalidateAllCachesForUser(String userId) {
        logger.debug("Invalidating all caches for user: {}", userId);
        invalidateUserCache(userId);
        invalidateUserListCaches();
        invalidateAddressListCachesForUser(userId);
    }

    @Override
    public void clearAllCaches() {
        logger.info("Clearing all caches");
        redisCacheUtil.clearAllCaches();
    }

    @Override
    public long getCacheSize() {
        return redisCacheUtil.getCacheSize();
    }

    @Override
    public boolean isCacheEnabled() {
        return "redis".equalsIgnoreCase(cacheType);
    }

    /**
     * Build cache key for user list based on pagination and filters
     */
    private String buildUserListCacheKey(int page, int size, String role) {
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append("page:").append(page)
                 .append(":size:").append(size);
        
        if (role != null && !role.trim().isEmpty()) {
            keyBuilder.append(":role:").append(role.toLowerCase());
        }
        
        return keyBuilder.toString();
    }

    /**
     * Build cache key for address list based on user and filters
     */
    private String buildAddressListCacheKey(String userId, String filters) {
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append("user:").append(userId);
        
        if (filters != null && !filters.trim().isEmpty()) {
            keyBuilder.append(":filters:").append(filters);
        }
        
        return keyBuilder.toString();
    }

    /**
     * Extract userId from a cache key for address lists.
     * This is a placeholder and needs actual implementation based on cache key format.
     * For now, it assumes a simple "user:{userId}" prefix.
     */
    private String extractUserIdFromAddressCacheKey(String cacheKey) {
        if (cacheKey.startsWith("user:")) {
            String[] parts = cacheKey.split(":");
            if (parts.length > 1) {
                return parts[1];
            }
        }
        return null;
    }
}
