package com.nuclei.user.util;

import com.nuclei.user.grpc.AuthContext;
import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.v1.messages.User;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserAuthorizationUtil {

  /**
   * Checks if the current request is authorized for the given user.
   *
   * @param targetUser The user being accessed
   * @throws StatusRuntimeException if unauthorized
   */
  public void authorize(User targetUser) {
    final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
    log.info("authorize: auth={}", auth);
    if (auth == null) {
      throw Status.UNAUTHENTICATED
          .withDescription("Missing/invalid token")
          .asRuntimeException();
    }

    boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());

    if (!allowed && !targetUser.getEmail().equalsIgnoreCase(auth.getSubjectEmail())) {
      throw Status.PERMISSION_DENIED
          .withDescription("Forbidden")
          .asRuntimeException();
    }
  }
}
