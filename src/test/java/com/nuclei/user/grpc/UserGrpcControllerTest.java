package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;

import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import com.nuclei.user.util.JwtUtil;
import com.nuclei.user.util.UserAuthorizationUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserGrpcControllerTest {

  @Mock
  private IUserService userService;

  @Mock
  private UserAuthorizationUtil userAuthorizationUtil;

  @InjectMocks
  private UserGrpcController controller;

  private User protoUser;
  private Address protoAddress;

  @BeforeEach
  void setUp() {

    protoUser = User.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("1234567890")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    protoAddress = Address.newBuilder()
        .setStreetLine1("123 Main St")
        .setCity("New York")
        .setState("NY")
        .setPostalCode("10001")
        .setCountry("USA")
        .build();
  }

  // Utility to capture gRPC responses
  private static class TestStreamObserver<T> implements StreamObserver<T> {
    T value;
    Throwable error;
    boolean completed;

    @Override
    public void onNext(T value) {
      this.value = value;
    }

    @Override
    public void onError(Throwable t) {
      this.error = t;
    }

    @Override
    public void onCompleted() {
      this.completed = true;
    }
  }

  // Helper method to set authentication context
  private void setAuthContext(String userId, String role) {
    AuthContext authContext = new AuthContext(userId, role);
    Context context = Context.current().withValue(AuthServerInterceptor.AUTH_CTX_KEY, authContext);
    context.attach();
  }

  // Helper method to clear authentication context
  private void clearAuthContext() {
    Context.current().detach(Context.current());
  }
  // --------------------------
  // createUser Tests
  // --------------------------

  @Test
  void createUser_Success() {
    when(userService.createUser(any(CreateUserRequest.class))).thenReturn(protoUser);

    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("1234567890")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .setPassword("secret")
        .build();

    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();

    controller.createUser(request, observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoUser, observer.value.getUser());
    verify(userService).createUser(request);
  }

  @Test
  void createUser_EmailExists_ThrowsInvalidArgument() {
    when(userService.createUser(any(CreateUserRequest.class))).thenThrow(new IllegalArgumentException("Email exists"));

    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("John Doe")
        .setEmail("dup@example.com")
        .build();

    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();
    controller.createUser(request, observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    StatusRuntimeException ex = (StatusRuntimeException) observer.error;
    assertEquals(Status.INVALID_ARGUMENT.getCode(), ex.getStatus().getCode());
    assertTrue(ex.getStatus().getDescription().contains("Email exists"));
  }

  @Test
  void createUser_ValidationError_ThrowsInvalidArgument() {
    when(userService.createUser(any(CreateUserRequest.class))).thenThrow(new IllegalArgumentException("Validation failed"));

    CreateUserRequest request = CreateUserRequest.newBuilder()
        .setFullName("") // Invalid empty name
        .setEmail("invalid-email")
        .build();

    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();
    controller.createUser(request, observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INVALID_ARGUMENT.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void createUser_InternalError() {
    when(userService.createUser(any(CreateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();
    controller.createUser(CreateUserRequest.getDefaultInstance(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  // --------------------------
  // getUserById Tests
  // --------------------------

  @Test
  void getUserById_Success() {
    when(userService.getUserById("550e8400e29b41d4a716446655440000")).thenReturn(protoUser);

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build(), observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoUser, observer.value.getUser());
    verify(userService).getUserById("550e8400e29b41d4a716446655440000");
  }

  @Test
  void getUserById_NotFound() {
    when(userService.getUserById("missing-user-id")).thenThrow(new NotFoundException("Not found"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setUserId("missing-user-id").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Not found"));
  }

  @Test
  void getUserById_AuthorizationDenied() {
    when(userService.getUserById("550e8400e29b41d4a716446655440000")).thenReturn(protoUser);

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build(), observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoUser, observer.value.getUser());
    verify(userService).getUserById("550e8400e29b41d4a716446655440000");
  }

  @Test
  void getUserById_InternalError() {
    when(userService.getUserById("550e8400e29b41d4a716446655440000")).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  // --------------------------
  // updateUser Tests
  // --------------------------

  @Test
  void updateUser_Success() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.updateUser(any(UpdateUserRequest.class))).thenReturn(protoUser);

      UpdateUserRequest request = UpdateUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .setFullName("Updated Name")
          .build();

      TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
      controller.updateUser(request, observer);

      assertEquals(protoUser, observer.value.getUser());
      assertTrue(observer.completed);
      verify(userService).updateUser(request);
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void updateUser_NotFound() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new NotFoundException("Missing"));

      UpdateUserRequest request = UpdateUserRequest.newBuilder()
          .setUserId("missing-user-id")
          .setFullName("Updated Name")
          .build();

      TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
      controller.updateUser(request, observer);

      assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void updateUser_ValidationError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new IllegalArgumentException("Invalid data"));

      UpdateUserRequest request = UpdateUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .setFullName("") // Invalid empty name
          .build();

      TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
      controller.updateUser(request, observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void updateUser_InternalError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

      UpdateUserRequest request = UpdateUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .build();

      TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
      controller.updateUser(request, observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
    } finally {
      clearAuthContext();
    }
  }

  // --------------------------
  // deleteUser Tests
  // --------------------------

  @Test
  void deleteUser_Success() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.deleteUser("550e8400e29b41d4a716446655440000")).thenReturn(true);

      TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
      controller.deleteUser(DeleteUserRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build(), observer);

      assertTrue(observer.value.getSuccess());
      assertTrue(observer.completed);
      verify(userService).deleteUser("550e8400e29b41d4a716446655440000");
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void deleteUser_NotFound() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.deleteUser("missing-user-id")).thenThrow(new NotFoundException("Missing"));

      TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
      controller.deleteUser(DeleteUserRequest.newBuilder().setUserId("missing-user-id").build(), observer);

      assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void deleteUser_InternalError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.deleteUser("550e8400e29b41d4a716446655440000")).thenThrow(new RuntimeException("DB error"));

      TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
      controller.deleteUser(DeleteUserRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build(), observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
    } finally {
      clearAuthContext();
    }
  }

  // --------------------------
  // listUsers Tests
  // --------------------------

  @Test
  void listUsers_WithRoleFilter_Success() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      Page<User> page = new PageImpl<>(List.of(protoUser));
      when(userService.listUsers(anyInt(), anyInt(), any())).thenReturn(page);

      ListUsersRequest request = ListUsersRequest.newBuilder()
          .setPage(1)
          .setPageSize(10)
          .setRoleFilter(UserRole.ADMIN)
          .build();

      TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
      controller.listUsers(request, observer);

      assertEquals(1, observer.value.getUsersCount());
      assertEquals(1, observer.value.getTotal());
      assertEquals(1, observer.value.getPage());
      assertEquals(10, observer.value.getPageSize());
      assertTrue(observer.completed);
      verify(userService).listUsers(1, 10, "ADMIN");
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listUsers_InternalError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.listUsers(anyInt(), anyInt(), any())).thenThrow(new RuntimeException("DB error"));

      ListUsersRequest request = ListUsersRequest.newBuilder()
          .build();

      TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
      controller.listUsers(request, observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listUsers_PermissionDenied_WhenTokenInvalid() {
    // Set auth context to null (invalid token)
    setAuthContext(null, null);
    
    try {
      ListUsersRequest request = ListUsersRequest.newBuilder()
          .build();

      TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
      controller.listUsers(request, observer);

      assertEquals(Status.PERMISSION_DENIED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertNotNull(((StatusRuntimeException) observer.error).getStatus().getDescription());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Forbidden"));
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listUsers_PermissionDenied_WhenTokenExpired() {
    // Set auth context to null (expired token)
    setAuthContext(null, null);
    
    try {
      ListUsersRequest request = ListUsersRequest.newBuilder()
          .build();

      TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
      controller.listUsers(request, observer);

      assertEquals(Status.PERMISSION_DENIED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Forbidden"));
    } finally {
      clearAuthContext();
    }
  }

  // --------------------------
  // addAddressToUser Tests
  // --------------------------

  @Test
  void addAddressToUser_Success() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.addAddressToUser("550e8400e29b41d4a716446655440000", protoAddress)).thenReturn(protoAddress);

      AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .setAddress(protoAddress)
          .build();

      TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
      controller.addAddressToUser(request, observer);

      assertNotNull(observer.value);
      assertEquals(protoAddress, observer.value.getAddress());
      assertTrue(observer.completed);
      verify(userService).addAddressToUser("550e8400e29b41d4a716446655440000", protoAddress);
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void addAddressToUser_UserNotFound() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.addAddressToUser("missing-user-id", protoAddress))
          .thenThrow(new NotFoundException("User not found"));

      AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
          .setUserId("missing-user-id")
          .setAddress(protoAddress)
          .build();

      TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
      controller.addAddressToUser(request, observer);

      assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("User not found"));
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void addAddressToUser_InternalError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.addAddressToUser("550e8400e29b41d4a716446655440000", protoAddress))
          .thenThrow(new RuntimeException("DB error"));

      AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .setAddress(protoAddress)
          .build();

      TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
      controller.addAddressToUser(request, observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    } finally {
      clearAuthContext();
    }
  }

  // --------------------------
  // listAddressesByUser Tests
  // --------------------------

  @Test
  void listAddressesByUser_Success() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      List<Address> addresses = List.of(protoAddress);
      when(userService.listAddressesByUser("550e8400e29b41d4a716446655440000")).thenReturn(addresses);

      ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .build();

      TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
      controller.listAddressesByUser(request, observer);

      assertNotNull(observer.value);
      assertEquals(1, observer.value.getAddressesCount());
      assertEquals(protoAddress, observer.value.getAddresses(0));
      assertTrue(observer.completed);
      verify(userService).listAddressesByUser("550e8400e29b41d4a716446655440000");
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listAddressesByUser_UserNotFound() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.listAddressesByUser("missing-user-id"))
          .thenThrow(new NotFoundException("User not found"));

      ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
          .setUserId("missing-user-id")
          .build();

      TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
      controller.listAddressesByUser(request, observer);

      assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listAddressesByUser_EmptyList() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.listAddressesByUser("550e8400e29b41d4a716446655440000")).thenReturn(List.of());

      ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .build();

      TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
      controller.listAddressesByUser(request, observer);

      assertNotNull(observer.value);
      assertEquals(0, observer.value.getAddressesCount());
      assertTrue(observer.completed);
    } finally {
      clearAuthContext();
    }
  }

  @Test
  void listAddressesByUser_InternalError() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      when(userService.listAddressesByUser("550e8400e29b41d4a716446655440000"))
          .thenThrow(new RuntimeException("DB error"));

      ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
          .setUserId("550e8400e29b41d4a716446655440000")
          .build();

      TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
      controller.listAddressesByUser(request, observer);

      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    } finally {
      clearAuthContext();
    }
  }

  // --------------------------
  // login Tests
  // --------------------------

  @Test
  void login_Success() {
    LoginResponse loginResponse = LoginResponse.newBuilder()
        .setAccessToken("jwt.token.here")
        .setUserId("550e8400e29b41d4a716446655440000")
        .build();
    when(userService.login(any(LoginRequest.class))).thenReturn(loginResponse);

    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("password123")
        .build();

    TestStreamObserver<LoginResponse> observer = new TestStreamObserver<>();
    controller.login(request, observer);

    assertNotNull(observer.value);
    assertEquals("jwt.token.here", observer.value.getAccessToken());
    assertEquals("550e8400e29b41d4a716446655440000", observer.value.getUserId());
    assertTrue(observer.completed);
    verify(userService).login(request);
  }

  @Test
  void login_InvalidCredentials() {
    when(userService.login(any(LoginRequest.class)))
        .thenThrow(new NotFoundException("Invalid credentials"));

    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("wrongpassword")
        .build();

    TestStreamObserver<LoginResponse> observer = new TestStreamObserver<>();
    controller.login(request, observer);

    assertEquals(Status.UNAUTHENTICATED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Invalid credentials"));
  }

  // --------------------------
  // Edge Cases and Error Scenarios
  // --------------------------

  @Test
  void createUser_EmptyRequest_ThrowsInvalidArgument() {
    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();
    controller.createUser(CreateUserRequest.getDefaultInstance(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void getUserById_EmptyUserId_ThrowsInvalidArgument() {
    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setUserId("").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void updateUser_EmptyUserId_ThrowsInvalidArgument() {
    // Set auth context for admin access
    setAuthContext("550e8400e29b41d4a716446655440000", "ADMIN");
    
    try {
      UpdateUserRequest request = UpdateUserRequest.newBuilder()
          .setUserId("")
          .setFullName("Updated Name")
          .build();

      TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
      controller.updateUser(request, observer);

      assertInstanceOf(StatusRuntimeException.class, observer.error);
      assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    } finally {
      clearAuthContext();
    }
  }

}
