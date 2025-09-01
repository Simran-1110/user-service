package com.nuclei.user.service;

import com.nuclei.user.grpc.AuthContext;
import com.nuclei.user.v1.messages.User;

public interface IAuthenticationService {

  /**
   * Authenticate the current request and return auth context
   */
  AuthContext authenticate();

  /**
   * Authorize access to a specific user resource
   * @param targetUserId The user ID being accessed
   * @throws SecurityException if access is denied
   */
  void authorizeUserAccess(String targetUserId);

  /**
   * Check if current user is admin
   * @return true if admin or super admin
   */
  boolean isAdmin();

  /**
   * Get current authenticated user ID
   * @return user ID or null if not authenticated
   */
  String getCurrentUserId();

  /**
   * Get current authenticated user role
   * @return user role or null if not authenticated
   */
  String getCurrentUserRole();
}
