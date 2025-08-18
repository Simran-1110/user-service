package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;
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

  @InjectMocks
  private UserGrpcController controller;

  private User protoUser;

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
  // createUser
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
  }

  @Test
  void createUser_InternalError() {
    when(userService.createUser(any(CreateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<CreateUserResponse> observer = new TestStreamObserver<>();
    controller.createUser(CreateUserRequest.getDefaultInstance(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // getUserById
  // --------------------------

  @Test
  void getUserById_Success() {
    when(userService.getUserById("1")).thenReturn(protoUser);

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setId("1").build(), observer);

    assertEquals(protoUser, observer.value.getUser());
    assertTrue(observer.completed);
  }

  @Test
  void getUserById_NotFound() {
    when(userService.getUserById("1")).thenThrow(new NotFoundException("Not found"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setId("1").build(), observer);

    assertInstanceOf(StatusRuntimeException.class, observer.error);
    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void getUserById_InternalError() {
    when(userService.getUserById("1")).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<GetUserByIdResponse> observer = new TestStreamObserver<>();
    controller.getUserById(GetUserByIdRequest.newBuilder().setId("1").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // updateUser
  // --------------------------

  @Test
  void updateUser_Success() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenReturn(protoUser);

    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setId("1")
        .setFullName("Updated Name")
        .build();

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(request, observer);

    assertEquals(protoUser, observer.value.getUser());
    assertTrue(observer.completed);
  }

  @Test
  void updateUser_NotFound() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new NotFoundException("Missing"));

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(UpdateUserRequest.newBuilder().setId("1").build(), observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void updateUser_InternalError() {
    when(userService.updateUser(any(UpdateUserRequest.class))).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<UpdateUserResponse> observer = new TestStreamObserver<>();
    controller.updateUser(UpdateUserRequest.newBuilder().setId("1").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // deleteUser
  // --------------------------

  @Test
  void deleteUser_Success() {
    when(userService.deleteUser("1")).thenReturn(true);

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setId("1").build(), observer);

    assertTrue(observer.value.getSuccess());
    assertTrue(observer.completed);
  }

  @Test
  void deleteUser_NotFound() {
    when(userService.deleteUser("1")).thenThrow(new NotFoundException("Missing"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setId("1").build(), observer);

    assertEquals(Status.NOT_FOUND.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void deleteUser_InternalError() {
    when(userService.deleteUser("1")).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<DeleteUserResponse> observer = new TestStreamObserver<>();
    controller.deleteUser(DeleteUserRequest.newBuilder().setId("1").build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  // --------------------------
  // listUsers
  // --------------------------

  @Test
  void listUsers_WithRoleFilter() {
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
    assertTrue(observer.completed);
  }

  @Test
  void listUsers_NoRoleFilter_DefaultsApplied() {
    Page<User> page = new PageImpl<>(List.of(protoUser));
    when(userService.listUsers(anyInt(), anyInt(), any(), anyString())).thenReturn(page);

    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setPage(0) // should default to 1
        .setPageSize(0) // should default to max
        .setRoleFilter(UserRole.DUMMY_USER_ROLE)
        .setAccessToken(JwtUtil.generateToken("admin@example.com", "SUPER_ADMIN"))
        .build();

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(request, observer);

    assertEquals(1, observer.value.getPage());
    assertEquals(Integer.MAX_VALUE, observer.value.getPageSize());
  }

  @Test
  void listUsers_InternalError() {
    when(userService.listUsers(anyInt(), anyInt(), any(), anyString())).thenThrow(new RuntimeException("DB error"));

    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(ListUsersRequest.newBuilder().setAccessToken(JwtUtil.generateToken("admin@example.com","ADMIN")).build(), observer);

    assertEquals(Status.INTERNAL.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }

  @Test
  void listUsers_PermissionDenied_WhenTokenInvalid() {
    TestStreamObserver<ListUsersResponse> observer = new TestStreamObserver<>();
    controller.listUsers(ListUsersRequest.newBuilder().setAccessToken("invalid.token").build(), observer);

    assertEquals(Status.PERMISSION_DENIED.getCode(), ((StatusRuntimeException) observer.error).getStatus().getCode());
  }
}
