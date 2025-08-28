package com.nuclei.user.service;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.Address;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ICacheService {

    /**
     * User caching operations
     */
    User getCachedUser(String userId);
    void cacheUser(String userId, User user);
    void invalidateUserCache(String userId);
    void invalidateAllUserCaches();

    /**
     * User list caching operations
     */
    Page<User> getCachedUserList(String cacheKey, int page, int size, String role);
    void cacheUserList(String cacheKey, Page<User> userList);
    void invalidateUserListCaches();

    /**
     * Address caching operations
     */
    Address getCachedAddress(String addressId);
    void cacheAddress(String addressId, Address address);
    void invalidateAddressCache(String addressId);
    void invalidateAllAddressCaches();

    /**
     * Address list caching operations
     */
    List<Address> getCachedAddressList(String cacheKey);
    void cacheAddressList(String cacheKey, List<Address> addressList);
    void invalidateAddressListCachesForUser(String userId);

    /**
     * Bulk cache invalidation operations
     */
    void invalidateAllCachesForUser(String userId);
    void clearAllCaches();

    /**
     * Cache statistics
     */
    long getCacheSize();
    boolean isCacheEnabled();
}
