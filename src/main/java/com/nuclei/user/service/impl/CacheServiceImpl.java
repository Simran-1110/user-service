package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.util.RedisCacheUtil;
import com.nuclei.user.util.CacheKeyUtil;
import com.nuclei.user.service.ICacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.ArrayList;

@Service
public class CacheServiceImpl implements ICacheService {

    private static final Logger logger = LoggerFactory.getLogger(CacheServiceImpl.class);

    private final RedisCacheUtil redisCacheUtil;
    private final String cacheType;
    private final CacheKeyUtil cacheKeyUtil;

    public CacheServiceImpl(RedisCacheUtil redisCacheUtil, 
                          @Value("${spring.cache.type}") String cacheType,
                          CacheKeyUtil cacheKeyUtil) {
        this.redisCacheUtil = redisCacheUtil;
        this.cacheType = cacheType;
        this.cacheKeyUtil = cacheKeyUtil;
    }

    @Override
    public UserEntity getCachedUser(String userId) {
        logger.debug("Attempting to get cached user for userId: {}", userId);
        try {
            Map<Object, Object> cachedUserMap = redisCacheUtil.getCachedUser(userId);
            if (cachedUserMap != null && !cachedUserMap.isEmpty()) {
                logger.debug("Cache hit for user with userId: {}", userId);
                UserEntity cachedUser = mapToUserEntity(cachedUserMap);
                if (cachedUser != null && cachedUser.getUserId() != null && !cachedUser.getUserId().isEmpty()) {
                    attachAddressesToUser(cachedUser);
                    logger.debug("Successfully retrieved cached user with addresses for userId: {}", userId);
                    return cachedUser;
                } else {
                    logger.warn("Cached user has invalid data for userId: {} - removing from cache", userId);
                    redisCacheUtil.invalidateUserCache(userId);
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached user for userId: {} - falling back to database", userId, e);
            try {
                redisCacheUtil.invalidateUserCache(userId);
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for userId: {}", userId, cleanupEx);
            }
        }
        logger.debug("Cache miss for user with userId: {}", userId);
        return null;
    }

    @Override
    public void cacheUser(String userId, UserEntity user) {
        if (user != null) {
            logger.debug("Caching user for userId: {}", userId);
            try {
                Map<String, Object> userMap = userEntityToMap(user);
                redisCacheUtil.cacheUser(userId, userMap);

                if (user.getAddresses() != null && !user.getAddresses().isEmpty()) {
                    cacheUserAddresses(userId, user.getAddresses());
                }
                
                logger.debug("Successfully cached user and addresses for userId: {}", userId);
            } catch (Exception e) {
                logger.error("Error caching user for userId: {} - caching disabled for this user", userId, e);
            }
        }
    }

    @Override
    public void invalidateUserCache(String userId) {
        logger.debug("Invalidating user cache for userId: {}", userId);
        redisCacheUtil.invalidateUserCache(userId);
        invalidateUserAddressCaches(userId);
    }

    @Override
    public Page<UserEntity> getCachedUserList(String cacheKey, int page, int size, String role) {
        logger.debug("Attempting to get cached user list for key: {}", cacheKey);
        try {
            String fullCacheKey = cacheKeyUtil.buildUserListCacheKey(page, size, role);
            Map<Object, Object> cachedUserListMap = redisCacheUtil.getCachedUserList(fullCacheKey);
            
            if (cachedUserListMap != null && !cachedUserListMap.isEmpty()) {
                logger.debug("Cache hit for user list with key: {}", fullCacheKey);
                try {
                    List<UserEntity> userList = mapToUserList(cachedUserListMap);
                    if (userList != null && !userList.isEmpty()) {
                        List<UserEntity> validUsers = userList.stream()
                            .filter(user -> user != null && user.getUserId() != null)
                            .collect(Collectors.toList());
                        
                        if (!validUsers.isEmpty()) {
                            batchAttachCachedAddressesToUsers(validUsers);
                            PageRequest pageRequest = PageRequest.of(page, size);
                            Page<UserEntity> reconstructedPage = new PageImpl<>(validUsers, pageRequest, validUsers.size());
                            logger.debug("Successfully reconstructed user list page with addresses for key: {}", fullCacheKey);
                            return reconstructedPage;
                        } else {
                            logger.warn("Failed to convert cached user list for key: {} - removing from cache", fullCacheKey);
                            invalidateUserListCaches();
                        }
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached user list for key: {} - removing from cache", fullCacheKey, conversionEx);
                    invalidateUserListCaches();
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached user list for key: {} - falling back to database", cacheKey, e);
            try {
                invalidateUserListCaches();
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for key: {}", cacheKey, cleanupEx);
            }
        }
        logger.debug("Cache miss for user list with key: {}", cacheKey);
        return null;
    }

    @Override
    public void cacheUserList(String cacheKey, Page<UserEntity> userList) {
        if (userList != null && userList.hasContent()) {
            logger.debug("Caching user list with key: {}", cacheKey);
            try {
                userList.getContent().forEach(user -> {
                    if (user.getUserId() != null) {
                        cacheUser(user.getUserId(), user);
                    }
                });

                Map<String, Object> userListMap = userPageToMap(userList);
                redisCacheUtil.cacheUserList(cacheKey, userListMap);
                logger.debug("Successfully cached user list with key: {}", cacheKey);
            } catch (Exception e) {
                logger.error("Error caching user list with key: {} - caching disabled", cacheKey, e);
            }
        }
    }

    @Override
    public void invalidateUserListCaches() {
        logger.debug("Invalidating all user list caches");
        redisCacheUtil.invalidateAllUserListCaches();
    }

    @Override
    public AddressEntity getCachedAddress(String addressId) {
        logger.debug("Attempting to get cached address for addressId: {}", addressId);
        try {
            Map<Object, Object> cachedAddressMap = redisCacheUtil.getCachedAddress(addressId);
            if (cachedAddressMap != null && !cachedAddressMap.isEmpty()) {
                logger.debug("Cache hit for address with addressId: {}", addressId);
                try {
                    AddressEntity cachedAddress = mapToAddressEntity(cachedAddressMap);
                    if (cachedAddress != null) {
                        logger.debug("Successfully retrieved cached address for addressId: {}", addressId);
                        return cachedAddress;
                    } else {
                        logger.warn("Cached address has invalid data for addressId: {} - removing from cache", addressId);
                        redisCacheUtil.invalidateAddressCache(addressId);
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached address for addressId: {} - removing from cache", addressId, conversionEx);
                    redisCacheUtil.invalidateAddressCache(addressId);
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached address for addressId: {} - falling back to database", addressId, e);
            try {
                redisCacheUtil.invalidateAddressCache(addressId);
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for addressId: {}", addressId, cleanupEx);
            }
        }
        logger.debug("Cache miss for address with addressId: {}", addressId);
        return null;
    }

    @Override
    public void cacheAddress(String addressId, AddressEntity address) {
        if (address != null) {
            logger.debug("Caching address for addressId: {}", addressId);
            try {
                Map<String, Object> addressMap = addressEntityToMap(address);
                redisCacheUtil.cacheAddress(addressId, addressMap);

                logger.debug("Successfully cached address for addressId: {}", addressId);
            } catch (Exception e) {
                logger.error("Error caching address for addressId: {} - caching disabled for this address", addressId, e);
            }
        }
    }

    @Override
    public void invalidateAddressCache(String addressId) {
        logger.debug("Invalidating address cache for addressId: {}", addressId);
        redisCacheUtil.invalidateAddressCache(addressId);
    }



    @Override
    public List<AddressEntity> getCachedAddressList(String cacheKey) {
        try {
            Map<Object, Object> cachedAddressListMap = redisCacheUtil.getCachedAddressList(cacheKey);
            if (cachedAddressListMap != null && !cachedAddressListMap.isEmpty()) {
                try {
                    List<AddressEntity> addressList = mapToAddressList(cachedAddressListMap);
                    if (addressList != null && !addressList.isEmpty()) {
                        List<AddressEntity> validAddresses = addressList.stream()
                            .filter(address -> address != null)
                            .collect(Collectors.toList());
                        
                        if (!validAddresses.isEmpty()) {
                            logger.debug("Cache hit for address list with key: {}", cacheKey);
                            return validAddresses;
                        } else {
                            logger.warn("Failed to convert cached address list for key: {} - removing from cache", cacheKey);
                            redisCacheUtil.invalidateAddressListCachesForUser(cacheKey);
                        }
                    }
                } catch (Exception conversionEx) {
                    logger.warn("Failed to convert cached address list for key: {} - removing from cache", cacheKey, conversionEx);
                    redisCacheUtil.invalidateAddressListCachesForUser(cacheKey);
                }
            }
        } catch (Exception e) {
            logger.error("Error retrieving cached address list for key: {} - falling back to database", cacheKey, e);
            try {
                redisCacheUtil.invalidateAddressListCachesForUser(cacheKey);
            } catch (Exception cleanupEx) {
                logger.warn("Failed to cleanup invalid cache for key: {}", cacheKey, cleanupEx);
            }
        }
        return null;
    }

    @Override
    public void cacheAddressList(String cacheKey, List<AddressEntity> addressList) {
        if (addressList != null && !addressList.isEmpty()) {
            logger.debug("Caching address list with key: {}", cacheKey);
            try {
                addressList.forEach(address -> {
                    if (address.getId() != null) {
                        cacheAddress(address.getId().toString(), address);
                    }
                });

                Map<String, Object> addressListMap = addressListToMap(addressList);
                redisCacheUtil.cacheAddressList(cacheKey, addressListMap);
                logger.debug("Successfully cached address list with key: {}", cacheKey);
            } catch (Exception e) {
                logger.error("Error caching address list with key: {} - caching disabled", cacheKey, e);
            }
        }
    }

    @Override
    public void invalidateAddressListCachesForUser(String userId) {
        logger.debug("Invalidating address list caches for user: {}", userId);
        redisCacheUtil.invalidateAddressListCachesForUser(userId);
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

    // -----------------------
    // Private conversion methods
    // -----------------------

    private Map<String, Object> userEntityToMap(UserEntity user) {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("fullName", user.getFullName());
        map.put("email", user.getEmail());
        map.put("phone", user.getPhone());
        map.put("gender", user.getGender());
        map.put("role", user.getRole());
        map.put("status", user.isStatus());
        
        // Store address IDs instead of full address objects to avoid circular references
        if (user.getAddresses() != null && !user.getAddresses().isEmpty()) {
            List<String> addressIds = user.getAddresses().stream()
                .map(address -> address.getId() != null ? address.getId().toString() : null)
                .filter(id -> id != null)
                .collect(Collectors.toList());
            map.put("addressIds", addressIds);
        }
        
        return map;
    }

    private UserEntity mapToUserEntity(Map<Object, Object> map) {
        UserEntity user = new UserEntity();
        user.setUserId((String) map.get("userId"));
        user.setFullName((String) map.get("fullName"));
        user.setEmail((String) map.get("email"));
        user.setPhone((String) map.get("phone"));
        user.setGender((String) map.get("gender"));
        user.setRole((String) map.get("role"));
        user.setStatus((Boolean) map.get("status"));
        
        // Note: addresses will be attached later via attachCachedAddressesToUser
        return user;
    }

    private Map<String, Object> addressEntityToMap(AddressEntity address) {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("addressId", address.getId());
        map.put("streetLine1", address.getStreetLine1());
        map.put("streetLine2", address.getStreetLine2());
        map.put("city", address.getCity());
        map.put("state", address.getState());
        map.put("postalCode", address.getPostalCode());
        map.put("country", address.getCountry());
        map.put("status", address.isStatus());
        
        // Store user ID instead of full user object to avoid circular references
        if (address.getUser() != null && address.getUser().getUserId() != null) {
            map.put("userId", address.getUser().getUserId());
        }
        
        return map;
    }

    private AddressEntity mapToAddressEntity(Map<Object, Object> map) {
        AddressEntity address = new AddressEntity();
        
        // Safely handle addressId conversion from Integer to Long
        Object addressIdObj = map.get("addressId");
        if (addressIdObj != null) {
            if (addressIdObj instanceof Integer) {
                address.setId(((Integer) addressIdObj).longValue());
            } else if (addressIdObj instanceof Long) {
                address.setId((Long) addressIdObj);
            } else if (addressIdObj instanceof String) {
                try {
                    address.setId(Long.parseLong((String) addressIdObj));
                } catch (NumberFormatException e) {
                    logger.warn("Invalid addressId format: {}", addressIdObj);
                    address.setId(null);
                }
            } else {
                logger.warn("Unsupported addressId type: {} for value: {}", addressIdObj.getClass().getSimpleName(), addressIdObj);
                address.setId(null);
            }
        } else {
            address.setId(null);
        }
        
        // Handle optional fields safely
        address.setStreetLine1((String) map.get("streetLine1"));
        address.setStreetLine2((String) map.get("streetLine2"));
        address.setCity((String) map.get("city"));
        address.setState((String) map.get("state"));
        address.setPostalCode((String) map.get("postalCode"));
        address.setCountry((String) map.get("country"));
        
        return address;
    }

    private Map<String, Object> userPageToMap(Page<UserEntity> userPage) {
        Map<String, Object> map = new HashMap<>();
        map.put("content", userPage.getContent().stream()
            .map(this::userEntityToMap)
            .collect(Collectors.toList()));
        map.put("totalElements", userPage.getTotalElements());
        map.put("totalPages", userPage.getTotalPages());
        map.put("size", userPage.getSize());
        map.put("number", userPage.getNumber());
        return map;
    }

    private List<UserEntity> mapToUserList(Map<Object, Object> map) {
        @SuppressWarnings("unchecked")
        List<Map<Object, Object>> contentMaps = (List<Map<Object, Object>>) map.get("content");
        if (contentMaps != null) {
            List<UserEntity> users = contentMaps.stream()
                .map(this::mapToUserEntity)
                .collect(Collectors.toList());
            
            // Ensure each user has mutable address list
            users.forEach(user -> {
                if (user.getAddresses() == null) {
                    user.setAddresses(new ArrayList<>());
                } else if (!(user.getAddresses() instanceof ArrayList)) {
                    user.setAddresses(new ArrayList<>(user.getAddresses()));
                }
            });
            
            return users;
        }
        return null;
    }

    private Map<String, Object> addressListToMap(List<AddressEntity> addressList) {
        Map<String, Object> map = new HashMap<>();
        map.put("addresses", addressList.stream()
            .map(this::addressEntityToMap)
            .collect(Collectors.toList()));
        map.put("count", addressList.size());
        return map;
    }

    private List<AddressEntity> mapToAddressList(Map<Object, Object> map) {
        @SuppressWarnings("unchecked")
        List<Map<Object, Object>> addressMaps = (List<Map<Object, Object>>) map.get("addresses");
        if (addressMaps != null) {
            return addressMaps.stream()
                .map(this::mapToAddressEntity)
                .collect(Collectors.toList());
        }
        return null;
    }

    // -----------------------
    // Private helper methods for address handling
    // -----------------------

    /**
     * Cache user addresses separately to avoid circular references
     */
    private void cacheUserAddresses(String userId, List<AddressEntity> addresses) {
        if (addresses != null && !addresses.isEmpty()) {
            // Cache each address individually
            addresses.forEach(address -> {
                if (address.getId() != null) {
                    cacheAddress(address.getId().toString(), address);
                }
            });

            String addressListKey = cacheKeyUtil.buildAddressListCacheKey(userId);
            cacheAddressList(addressListKey, addresses);

            logger.debug("Cached {} addresses for user: {}", addresses.size(), userId);
        }
    }

    /**
     * Simplified method to attach addresses to users efficiently
     * This reduces complexity by directly mapping addresses to users
     */
    private void attachAddressesToUser(UserEntity user) {
        if (user == null || user.getUserId() == null) {
            return;
        }
        
        try {
            String addressListKey = cacheKeyUtil.buildAddressListCacheKey(user.getUserId());
            List<AddressEntity> cachedAddresses = getCachedAddressList(addressListKey);
            
            if (cachedAddresses != null && !cachedAddresses.isEmpty()) {
                user.setAddresses(new ArrayList<>(cachedAddresses));
                logger.debug("Attached {} cached addresses to user: {}", cachedAddresses.size(), user.getUserId());
                return;
            }
            
            // If no cached addresses, set empty list
            user.setAddresses(new ArrayList<>());
            logger.debug("No cached addresses found for user: {} - setting empty list", user.getUserId());
            
        } catch (Exception e) {
            logger.warn("Failed to attach addresses to user: {} - setting empty list", user.getUserId(), e);
            user.setAddresses(new ArrayList<>());
        }
    }

    /**
     * Batch attach cached addresses to multiple users efficiently
     */
    private void batchAttachCachedAddressesToUsers(List<UserEntity> users) {
        if (users == null || users.isEmpty()) {
            return;
        }
        
        try {
            for (UserEntity user : users) {
                if (user != null) {
                    attachAddressesToUser(user);
                }
            }
            logger.debug("Batch attached addresses to {} users", users.size());
        } catch (Exception e) {
            logger.warn("Failed to batch attach addresses to users - setting empty lists", e);
            users.forEach(user -> {
                if (user != null) {
                    user.setAddresses(new ArrayList<>());
                }
            });
        }
    }

    /**
     * Invalidate all address caches for a specific user
     */
    private void invalidateUserAddressCaches(String userId) {
        try {

            Map<Object, Object> userMap = redisCacheUtil.getCachedUser(userId);
            if (userMap != null && userMap.containsKey("addressIds")) {
                @SuppressWarnings("unchecked")
                List<String> addressIds = (List<String>) userMap.get("addressIds");
                if (addressIds != null) {
                    addressIds.forEach(this::invalidateAddressCache);
                    logger.debug("Invalidated {} address caches for user: {}", addressIds.size(), userId);
                }
            }

            invalidateAddressListCachesForUser(userId);
        } catch (Exception e) {
            logger.warn("Failed to invalidate address caches for user: {}", userId, e);
        }
    }
}
