package com.nuclei.user.grpc;

import com.nuclei.user.util.SecurityUtils;
import io.grpc.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServerInterceptorTest {

  private AuthServerInterceptor interceptor;
  private ServerCall<Object, Object> serverCall;
  private Metadata headers;
  private ServerCallHandler<Object, Object> callHandler;

  @BeforeEach
  void setUp() {
    interceptor = new AuthServerInterceptor();
    serverCall = mock(ServerCall.class);
    headers = new Metadata();
    callHandler = mock(ServerCallHandler.class);
  }

  @Test
  void interceptCall_ValidBearerToken_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn("ADMIN");
      when(mockClaims.get("userId", String.class)).thenReturn("user123");
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_NoAuthorizationHeader_Success() {
    // Setup
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    when(callHandler.startCall(any(), any())).thenReturn(mockListener);

    // Execute
    ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

    // Verify
    assertNotNull(result);
    verify(callHandler).startCall(any(), any());
  }

  @Test
  void interceptCall_InvalidTokenFormat_Success() {
    // Setup
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "InvalidFormat");
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    when(callHandler.startCall(any(), any())).thenReturn(mockListener);

    // Execute
    ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

    // Verify
    assertNotNull(result);
    verify(callHandler).startCall(any(), any());
  }

  @Test
  void interceptCall_TokenParsingException_Success() {
    // Setup
    String invalidToken = "invalid.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + invalidToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      securityMock.when(() -> SecurityUtils.parseJwtClaims(invalidToken)).thenThrow(new RuntimeException("Token parsing failed"));
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_CaseInsensitiveBearer_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "bearer " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn("ADMIN");
      when(mockClaims.get("userId", String.class)).thenReturn("user123");
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_EmptyToken_Success() {
    // Setup
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer ");
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    when(callHandler.startCall(any(), any())).thenReturn(mockListener);

    // Execute
    ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

    // Verify
    assertNotNull(result);
    verify(callHandler).startCall(any(), any());
  }

  @Test
  void interceptCall_MixedCaseAuthorizationHeader_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "BeArEr " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn("ADMIN");
      when(mockClaims.get("userId", String.class)).thenReturn("user123");
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_ClaimsWithNullValues_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn(null);
      when(mockClaims.get("userId", String.class)).thenReturn(null);
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_ClaimsWithEmptyValues_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn("");
      when(mockClaims.get("userId", String.class)).thenReturn("");
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }

  @Test
  void interceptCall_ContextPropagation_Success() {
    // Setup
    String validToken = "valid.jwt.token";
    headers.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + validToken);
    
    ServerCall.Listener<Object> mockListener = mock(ServerCall.Listener.class);
    
    try (MockedStatic<SecurityUtils> securityMock = Mockito.mockStatic(SecurityUtils.class)) {
      io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
      when(mockClaims.get("role", String.class)).thenReturn("ADMIN");
      when(mockClaims.get("userId", String.class)).thenReturn("user123");
      
      securityMock.when(() -> SecurityUtils.parseJwtClaims(validToken)).thenReturn(mockClaims);
      when(callHandler.startCall(any(), any())).thenReturn(mockListener);

      // Execute
      ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, callHandler);

      // Verify
      assertNotNull(result);
      verify(callHandler).startCall(any(), any());
    }
  }
}
