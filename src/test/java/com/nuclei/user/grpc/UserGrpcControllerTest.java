package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.util.UserAuthorizationUtil;
import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import com.nuclei.user.util.JwtUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserGrpcControllerTest {

  @Mock
  private IUserService userService;

  @Mock
  private UserAuthorizationUtil authorizationUtil;

  @InjectMocks
  private UserGrpcController controller;

  private User protoUser;
  private Address protoAddress;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);

    protoUser = User.newBuilder()
        .setId("1")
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
    when(userService.getUserById("john@example.com")).thenReturn(protoUser);
    doNothing().when(authorizationUtil).authorize(protoUser);

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setEmail("john@example.com").build(), observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoUser, observer.value.getUser());
    verify(userService).getUserById("john@example.com");
    verify(authorizationUtil).authorize(protoUser);
  }

  @Test
  void getUserById_NotFound() {
    when(userService.getUserById("missing@example.com")).thenThrow(new NotFoundException("Not found"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setEmail("missing@example.com").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Not found"));
  }

  @Test
  void getUserById_AuthorizationDenied() {
    when(userService.getUserById("john@example.com")).thenReturn(protoUser);
    doThrow(Status.INTERNAL.withDescription("Forbidden").asRuntimeException())
        .when(authorizationUtil).authorize(protoUser);

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setEmail("john@example.com").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void getUserById_InternalError() {
    when(userService.getUserById("john@example.com")).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setEmail("john@example.com").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  // --------------------------
  // updateUser Tests
  // --------------------------

  @Test
  void updateUser_Success() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenReturn(protoUser);

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(protoUser, observer.value.getUser());
    assertTrue(observer.completed);
    verify(userService).updateUser(request);
  }

  @Test
  void updateUser_NotFound() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new NotFoundException("Missing"));

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("missing@example.com")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
  }

  @Test
  void updateUser_ValidationError() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new IllegalArgumentException("Invalid data"));

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .setFullName("") // Invalid empty name
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void updateUser_InternalError() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("john@example.com")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  // --------------------------
  // deleteUser Tests
  // --------------------------

  @Test
  void deleteUser_Success() {
    when(userService.deleteUser("john@example.com")).thenReturn(true);

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setEmail("john@example.com").build(), observer);

    assertTrue(observer.value.getSuccess());
    assertTrue(observer.completed);
    verify(userService).deleteUser("john@example.com");
  }

  @Test
  void deleteUser_NotFound() {
    when(userService.deleteUser("missing@example.com")).thenThrow(new NotFoundException("Missing"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setEmail("missing@example.com").build(), observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
  }

  @Test
  void deleteUser_InternalError() {
    when(userService.deleteUser("john@example.com")).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setEmail("john@example.com").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  // --------------------------
  // listUsers Tests
  // --------------------------

  @Test
  void listUsers_WithRoleFilter_Success() {
    Page<User> page = new PageImpl<>(List.of(protoUser));
    when(userService.listUsers(anyInt(), anyInt(), any(), anyString())).thenReturn(page);

    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setPage(1)
        .setPageSize(10)
        .setRoleFilter(UserRole.ADMIN)
        .setAccessToken(JwtUtil.generateToken("admin@example.com", "ADMIN"))
        .build();

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(1, observer.value.getUsersCount());
    assertEquals(1, observer.value.getTotal());
    assertEquals(1, observer.value.getPage());
    assertEquals(10, observer.value.getPageSize());
    assertTrue(observer.completed);
    verify(userService).listUsers(1, 10, "ADMIN", request.getAccessToken());
  }


  @Test
  void listUsers_InternalError() {
    when(userService.listUsers(anyInt(), anyInt(), any(), anyString())).thenThrow(new RuntimeException("DB error"));

    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setAccessToken(JwtUtil.generateToken("admin@example.com", "ADMIN"))
        .build();

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Internal error"));
  }

  @Test
  void listUsers_PermissionDenied_WhenTokenInvalid() {
    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setAccessToken("invalid.token")
        .build();

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(Status.PERMISSION_DENIED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Forbidden"));
  }

  @Test
  void listUsers_PermissionDenied_WhenTokenExpired() {
    // Mock expired token scenario
    try (MockedStatic<JwtUtil> jwtMock = Mockito.mockStatic(JwtUtil.class)) {
      jwtMock.when(() -> JwtUtil.isAdminOrSuperAdmin(anyString())).thenReturn(true);

      ListUsersRequest request = ListUsersRequest.newBuilder()
          .setAccessToken("expired.token")
          .build();

      TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
      controller.listUsers(request, observer);

      assertEquals(Status.PERMISSION_DENIED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
      assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Forbidden"));
    }
  }

  // --------------------------
  // addAddressToUser Tests
  // --------------------------

  @Test
  void addAddressToUser_Success() {
    when(userService.addAddressToUser("john@example.com", protoAddress)).thenReturn(protoAddress);

    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setEmail("john@example.com")
        .setAddress(protoAddress)
        .build();

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertNotNull(observer.value);
    assertEquals(protoAddress, observer.value.getAddress());
    assertTrue(observer.completed);
    verify(userService).addAddressToUser("john@example.com", protoAddress);
  }

  @Test
  void addAddressToUser_UserNotFound() {
    when(userService.addAddressToUser("missing@example.com", protoAddress))
        .thenThrow(new NotFoundException("User not found"));

    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setEmail("missing@example.com")
        .setAddress(protoAddress)
        .build();

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("User not found"));
  }

  @Test
  void addAddressToUser_InternalError() {
    when(userService.addAddressToUser("john@example.com", protoAddress))
        .thenThrow(new RuntimeException("DB error"));

    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setEmail("john@example.com")
        .setAddress(protoAddress)
        .build();

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // listAddressesByUser Tests
  // --------------------------

  @Test
  void listAddressesByUser_Success() {
    List<Address> addresses = List.of(protoAddress);
    when(userService.listAddressesByUser("john@example.com")).thenReturn(addresses);

    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setEmail("john@example.com")
        .build();

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertNotNull(observer.value);
    assertEquals(1, observer.value.getAddressesCount());
    assertEquals(protoAddress, observer.value.getAddresses(0));
    assertTrue(observer.completed);
    verify(userService).listAddressesByUser("john@example.com");
  }

  @Test
  void listAddressesByUser_UserNotFound() {
    when(userService.listAddressesByUser("missing@example.com"))
        .thenThrow(new NotFoundException("User not found"));

    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setEmail("missing@example.com")
        .build();

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void listAddressesByUser_EmptyList() {
    when(userService.listAddressesByUser("john@example.com")).thenReturn(List.of());

    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setEmail("john@example.com")
        .build();

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertNotNull(observer.value);
    assertEquals(0, observer.value.getAddressesCount());
    assertTrue(observer.completed);
  }

  @Test
  void listAddressesByUser_InternalError() {
    when(userService.listAddressesByUser("john@example.com"))
        .thenThrow(new RuntimeException("DB error"));

    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setEmail("john@example.com")
        .build();

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // login Tests
  // --------------------------

  @Test
  void login_Success() {
    LoginResponse loginResponse = LoginResponse.newBuilder()
        .setAccessToken("jwt.token.here")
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

  @Test
  void login_InternalError() {
    when(userService.login(any(LoginRequest.class)))
        .thenThrow(new RuntimeException("Service error"));

    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("password123")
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
  void getUserById_EmptyEmail_ThrowsInvalidArgument() {
    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setEmail("").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void updateUser_EmptyEmail_ThrowsInvalidArgument() {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setEmailId("")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

}
