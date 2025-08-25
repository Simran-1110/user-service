package com.nuclei.user.grpc;

import com.nuclei.user.util.JwtUtil;
import io.grpc.*;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AuthServerInterceptor implements ServerInterceptor {
  public static final Context.Key<AuthContext> AUTH_CTX_KEY = Context.key("auth_ctx");
  private static final Metadata.Key<String> AUTH_HEADER = Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

  @Override
  public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
      final ServerCall<ReqT, RespT> call,
      final Metadata headers,
      final ServerCallHandler<ReqT, RespT> next
  ) {
    final String authHeader = headers.get(AUTH_HEADER);
    log.info("interceptCall: authHeader={}", authHeader);
    AuthContext auth = null;
    if (authHeader != null && authHeader.toLowerCase().startsWith("bearer ")) {
      final String token = authHeader.substring(7);
      try {
        final var claims = JwtUtil.parseClaims(token);
        final String email = claims.getSubject();
        final String role = claims.get("role", String.class);
        final String userId = claims.get("userId", String.class);

        log.info("Parsed claims: email={}, role={}, userId={}", email, role, userId);
        auth = new AuthContext(userId, role);
      } catch (Exception ignore) {
        auth = null;
      }
    }
    final Context ctx = Context.current().withValue(AUTH_CTX_KEY, auth);
    return Contexts.interceptCall(ctx, call, headers, next);
  }
}


