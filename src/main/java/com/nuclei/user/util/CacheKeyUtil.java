package com.nuclei.user.util;

import org.springframework.stereotype.Component;

/**
 * Utility class for building consistent cache keys across the application.
 */
@Component
public class CacheKeyUtil {

    private static final String USER_PREFIX = "user";
    private static final String ADDRESS_PREFIX = "address";
    private static final String USER_LIST_PREFIX = "user-list";
    private static final String ADDRESS_LIST_PREFIX = "address-list";
    private static final String PAGE_PREFIX = "page";
    private static final String SIZE_PREFIX = "size";
    private static final String ROLE_PREFIX = "role";
    private static final String FILTERS_PREFIX = "filters";
    private static final String SEPARATOR = ":";

    /**
     * Build cache key for user list based on pagination and filters.
     * 
     * @param page the page number
     * @param size the page size
     * @param role optional role filter
     * @return formatted cache key string
     */
    public String buildUserListCacheKey(final int page, final int size, final String role) {
        final StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(PAGE_PREFIX).append(SEPARATOR).append(page)
                 .append(SEPARATOR).append(SIZE_PREFIX).append(SEPARATOR).append(size);
        
        if (role != null && !role.trim().isEmpty()) {
            keyBuilder.append(SEPARATOR).append(ROLE_PREFIX).append(SEPARATOR)
                     .append(role.toLowerCase());
        }
        
        return keyBuilder.toString();
    }

    /**
     * Build cache key for address list based on user and filters.
     * 
     * @param userId the user ID
     * @param filters optional filters string
     * @return formatted cache key string
     */
    public String buildAddressListCacheKey(final String userId, final String filters) {
        final StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(USER_PREFIX).append(SEPARATOR).append(userId);
        
        if (filters != null && !filters.trim().isEmpty()) {
            keyBuilder.append(SEPARATOR).append(FILTERS_PREFIX).append(SEPARATOR).append(filters);
        }
        
        return keyBuilder.toString();
    }

    /**
     * Build cache key for address list based on user.
     * 
     * @param userId the user ID
     * @return formatted cache key string
     */
    public String buildAddressListCacheKey(final String userId) {
        return String.format("%s%s%s%s%s", USER_PREFIX, SEPARATOR, userId, SEPARATOR, ADDRESS_LIST_PREFIX);
    }

    /**
     * Build cache key for user.
     * 
     * @param userId the user ID
     * @return formatted cache key string
     */
    public String buildUserCacheKey(final String userId) {
        return String.format("%s%s%s", USER_PREFIX, SEPARATOR, userId);
    }

    /**
     * Build cache key for address.
     * 
     * @param addressId the address ID
     * @return formatted cache key string
     */
    public String buildAddressCacheKey(final String addressId) {
        return String.format("%s%s%s", ADDRESS_PREFIX, SEPARATOR, addressId);
    }

    /**
     * Extract userId from a cache key for address lists.
     * This method assumes a simple "user:{userId}" prefix format.
     * 
     * @param cacheKey the cache key to extract from
     * @return the extracted userId or null if not found
     */
    public String extractUserIdFromAddressCacheKey(final String cacheKey) {
        if (cacheKey != null && cacheKey.startsWith(USER_PREFIX + SEPARATOR)) {
            final String[] parts = cacheKey.split(SEPARATOR);
            if (parts.length > 1) {
                return parts[1];
            }
        }
        return null;
    }
}
