package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.service.ILoginService;
import com.nuclei.user.mapper.UserResponseMapper;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;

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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserGrpcControllerTest {

  @Mock
  private IUserService userService;

  @Mock
  private ILoginService loginService;

  @Mock
  private UserResponseMapper responseMapper;

  @Mock
  private UserProtoMapper protoMapper;

  @InjectMocks
  private UserGrpcController controller;

  private User protoUser;
  private Address protoAddress;
  private UserEntity userEntity;
  private AddressEntity addressEntity;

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

    // Create mock entities
    userEntity = new UserEntity();
    userEntity.setUserId("550e8400e29b41d4a716446655440000");
    userEntity.setFullName("John Doe");
    userEntity.setEmail("john@example.com");
    userEntity.setPhone("1234567890");
    userEntity.setGender("MALE");
    userEntity.setRole("ADMIN");

    addressEntity = new AddressEntity();
    addressEntity.setStreetLine1("123 Main St");
    addressEntity.setCity("New York");
    addressEntity.setState("NY");
    addressEntity.setPostalCode("10001");
    addressEntity.setCountry("USA");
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
    when(userService.createUser(any(CreateUserRequest.class))).thenReturn(userEntity);
    when(protoMapper.userToProtoWithAddresses(userEntity)).thenReturn(protoUser);
    when(responseMapper.toCreateUserResponse(protoUser)).thenReturn(CreateUserResponse.newBuilder().setUser(protoUser).build());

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
    verify(protoMapper).userToProtoWithAddresses(userEntity);
    verify(responseMapper).toCreateUserResponse(protoUser);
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
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to create user"));
  }

  // --------------------------
  // getUserById Tests
  // --------------------------

  @Test
  void getUserById_Success() {
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build();
    when(userService.getUserById(request)).thenReturn(userEntity);
    when(protoMapper.userToProtoWithAddresses(userEntity)).thenReturn(protoUser);
    when(responseMapper.toGetUserByIdResponse(protoUser)).thenReturn(GetUserByIdResponse.newBuilder().setUser(protoUser).build());

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(request, observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoUser, observer.value.getUser());
    verify(userService).getUserById(request);
    verify(protoMapper).userToProtoWithAddresses(userEntity);
    verify(responseMapper).toGetUserByIdResponse(protoUser);
  }

  @Test
  void getUserById_NotFound() {
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId("missing-user-id").build();
    when(userService.getUserById(request)).thenThrow(new NotFoundException("Not found"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(request, observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Not found"));
  }

  @Test
  void getUserById_InternalError() {
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build();
    when(userService.getUserById(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to retrieve user"));
  }

  // --------------------------
  // updateUser Tests
  // --------------------------

  @Test
  void updateUser_Success() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenReturn(userEntity);
    when(protoMapper.userToProtoWithAddresses(userEntity)).thenReturn(protoUser);
    when(responseMapper.toUpdateUserResponse(protoUser)).thenReturn(UpdateUserResponse.newBuilder().setUser(protoUser).build());

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(protoUser, observer.value.getUser());
    assertTrue(observer.completed);
    verify(userService).updateUser(request);
    verify(protoMapper).userToProtoWithAddresses(userEntity);
    verify(responseMapper).toUpdateUserResponse(protoUser);
  }

  @Test
  void updateUser_NotFound() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new NotFoundException("Missing"));

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("missing-user-id")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
  }

  @Test
  void updateUser_InternalError() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to update user"));
  }

  // --------------------------
  // deleteUser Tests
  // --------------------------

  @Test
  void deleteUser_Success() {
    DeleteUserRequest request = DeleteUserRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build();
    when(userService.deleteUser(request)).thenReturn(true);
    when(responseMapper.toDeleteUserResponse(true)).thenReturn(DeleteUserResponse.newBuilder().setSuccess(true).build());

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(request, observer);

    assertTrue(observer.value.getSuccess());
    assertTrue(observer.completed);
    verify(userService).deleteUser(request);
    verify(responseMapper).toDeleteUserResponse(true);
  }

  @Test
  void deleteUser_NotFound() {
    DeleteUserRequest request = DeleteUserRequest.newBuilder().setUserId("missing-user-id").build();
    when(userService.deleteUser(request)).thenThrow(new NotFoundException("Missing"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Missing"));
  }

  @Test
  void deleteUser_InternalError() {
    DeleteUserRequest request = DeleteUserRequest.newBuilder().setUserId("550e8400e29b41d4a716446655440000").build();
    when(userService.deleteUser(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to delete user"));
  }

  // --------------------------
  // listUsers Tests
  // --------------------------

  @Test
  void listUsers_Success() {
    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setPage(1)
        .setPageSize(10)
        .setRoleFilter(UserRole.ADMIN)
        .build();

    Page<UserEntity> userPage = new PageImpl<>(List.of(userEntity));
    Page<User> protoPage = new PageImpl<>(List.of(protoUser));
    
    when(userService.listUsers(request)).thenReturn(userPage);
    when(protoMapper.userToProtoWithAddresses(userEntity)).thenReturn(protoUser);
    when(responseMapper.toListUsersResponse(protoPage, 1, 10)).thenReturn(
        ListUsersResponse.newBuilder()
            .addUsers(protoUser)
            .setTotal(1)
            .setPage(1)
            .setPageSize(10)
            .build()
    );

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(1, observer.value.getUsersCount());
    assertEquals(1, observer.value.getTotal());
    assertEquals(1, observer.value.getPage());
    assertEquals(10, observer.value.getPageSize());
    assertTrue(observer.completed);
    verify(userService).listUsers(request);
    verify(protoMapper).userToProtoWithAddresses(userEntity);
    verify(responseMapper).toListUsersResponse(any(Page.class), eq(1), eq(10));
  }

  @Test
  void listUsers_InternalError() {
    ListUsersRequest request = ListUsersRequest.newBuilder().build();
    when(userService.listUsers(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to list users"));
  }

  // --------------------------
  // addAddressToUser Tests
  // --------------------------

  @Test
  void addAddressToUser_Success() {
    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setAddress(protoAddress)
        .build();

    when(userService.addAddressToUser(request)).thenReturn(addressEntity);
    when(protoMapper.toProto(addressEntity)).thenReturn(protoAddress);
    when(responseMapper.toAddAddressToUserResponse(protoAddress)).thenReturn(
        AddAddressToUserResponse.newBuilder().setAddress(protoAddress).build()
    );

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertNotNull(observer.value);
    assertTrue(observer.completed);
    assertEquals(protoAddress, observer.value.getAddress());
    verify(userService).addAddressToUser(request);
    verify(protoMapper).toProto(addressEntity);
    verify(responseMapper).toAddAddressToUserResponse(protoAddress);
  }

  @Test
  void addAddressToUser_NotFound() {
    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setUserId("missing-user-id")
        .setAddress(protoAddress)
        .build();

    when(userService.addAddressToUser(request)).thenThrow(new NotFoundException("User not found"));

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("User not found"));
  }

  @Test
  void addAddressToUser_InternalError() {
    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setAddress(protoAddress)
        .build();

    when(userService.addAddressToUser(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<AddAddressToUserResponse> observer = new TestStreamObserver<>();
    controller.addAddressToUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to add address"));
  }

  // --------------------------
  // listAddressesByUser Tests
  // --------------------------

  @Test
  void listAddressesByUser_Success() {
    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .build();

    List<AddressEntity> addressEntities = List.of(addressEntity);
    List<Address> addresses = List.of(protoAddress);

    when(userService.listAddressesByUser(request)).thenReturn(addressEntities);
    when(protoMapper.toProto(addressEntity)).thenReturn(protoAddress);
    when(responseMapper.toListAddressesByUserResponse(addresses)).thenReturn(
        ListAddressesByUserResponse.newBuilder().addAllAddresses(addresses).build()
    );

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertEquals(1, observer.value.getAddressesCount());
    assertTrue(observer.completed);
    verify(userService).listAddressesByUser(request);
    verify(protoMapper).toProto(addressEntity);
    verify(responseMapper).toListAddressesByUserResponse(addresses);
  }

  @Test
  void listAddressesByUser_NotFound() {
    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setUserId("missing-user-id")
        .build();

    when(userService.listAddressesByUser(request)).thenThrow(new NotFoundException("User not found"));

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("User not found"));
  }

  @Test
  void listAddressesByUser_InternalError() {
    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .build();

    when(userService.listAddressesByUser(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<ListAddressesByUserResponse> observer = new TestStreamObserver<>();
    controller.listAddressesByUser(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Failed to list addresses"));
  }

  // --------------------------
  // login Tests
  // --------------------------

  @Test
  void login_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("password")
        .build();

    LoginResponse expectedResponse = LoginResponse.newBuilder()
        .setAccessToken("jwt-token")
        .setUserId("550e8400e29b41d4a716446655440000")
        .build();

    when(loginService.login(request)).thenReturn(expectedResponse);

    TestStreamObserver<LoginResponse> observer = new TestStreamObserver<>();
    controller.login(request, observer);

    assertEquals(expectedResponse, observer.value);
    assertTrue(observer.completed);
    verify(loginService).login(request);
  }

  @Test
  void login_InvalidCredentials() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("invalid@example.com")
        .setPassword("wrong-password")
        .build();

    when(loginService.login(request)).thenThrow(new NotFoundException("Invalid credentials"));

    TestStreamObserver<LoginResponse> observer = new TestStreamObserver<>();
    controller.login(request, observer);

    assertEquals(Status.UNAUTHENTICATED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Invalid credentials"));
  }

  @Test
  void login_InternalError() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("password")
        .build();

    when(loginService.login(request)).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<LoginResponse> observer = new TestStreamObserver<>();
    controller.login(request, observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
    assertTrue(((StatusRuntimeException) observer.error).getStatus().getDescription().contains("Login failed"));
  }
}
