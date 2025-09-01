package com.nuclei.user.service.impl;

import com.nuclei.user.exception.SecurityException;
import com.nuclei.user.grpc.AuthContext;
import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.service.IAuthenticationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthenticationServiceImpl implements IAuthenticationService {

  @Override
  public AuthContext authenticate() {
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    if (auth == null) {
      throw new SecurityException("Authentication required");
    }
    return auth;
  }

  @Override
  public void authorizeUserAccess(String targetUserId) {
    final AuthContext auth = authenticate();
    
    // Admin or super admin can access any user
    if (isAdmin()) {
      return;
    }
    
    // Regular users can only access their own data
    if (!targetUserId.equals(auth.getUserId())) {
      throw new SecurityException("Access denied: insufficient privileges");
    }
  }

  @Override
  public boolean isAdmin() {
    final AuthContext auth = authenticate();
    return "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
  }

  @Override
  public String getCurrentUserId() {
    final AuthContext auth = authenticate();
    return auth.getUserId();
  }

  @Override
  public String getCurrentUserRole() {
    final AuthContext auth = authenticate();
    return auth.getRole();
  }
}
