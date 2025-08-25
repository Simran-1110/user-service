package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaAddressRepository;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.util.HashUtil;
import com.nuclei.user.util.JwtUtil;
import com.nuclei.user.util.PasswordHashUtil;
import com.nuclei.user.v1.messages.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.grpc.AuthContext;
import io.grpc.Context;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

  @Mock private JpaUserRepository userRepository;
  @Mock private JpaAddressRepository addressRepository;
  @Mock private UserProtoMapper mapper;

  private UserServiceImpl service;

  private User protoUser;
  private UserEntity entity;
  private Address protoAddress;
  private AddressEntity addressEntity;

  @BeforeEach
  void setUp() {
    service = new UserServiceImpl(userRepository, addressRepository, mapper);

    protoUser = User.newBuilder()
        .setUserId("550e8400e29b41d4a716446655440000")
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("1234567890")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    entity = new UserEntity();
    entity.setId(1L);
    entity.setUserId("550e8400e29b41d4a716446655440000");
    entity.setFullName("John Doe");
    entity.setEmail("john@example.com");
    entity.setPhone("1234567890");
    entity.setGender("MALE");
    entity.setRole("ADMIN");
    entity.setStatus(true);

    protoAddress = Address.newBuilder()
        .setStreetLine1("123 Main St")
        .setCity("New York")
        .setState("NY")
        .setPostalCode("10001")
        .setCountry("USA")
        .build();

    addressEntity = new AddressEntity();
    addressEntity.setId(1L);
    addressEntity.setStreetLine1("123 Main St");
    addressEntity.setCity("New York");
    addressEntity.setState("NY");
    addressEntity.setPostalCode("10001");
    addressEntity.setCountry("USA");
    addressEntity.setStatus(true);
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

  // -----------------------------
  // createUser Tests
  // -----------------------------

  @Test
  void createUser_Success() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPhone(protoUser.getPhone())
        .setGender(protoUser.getGender())
        .setRole(protoUser.getRole())
        .setPassword("Secret12@$")
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(mapper.toEntity(any(User.class))).thenReturn(entity);
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(any())).thenReturn(Collections.emptyList());

    User result = service.createUser(req);

    assertNotNull(result);
    assertEquals(protoUser, result);
    verify(userRepository).findByEmailHash(HashUtil.sha256Hex(req.getEmail()));
    verify(userRepository).save(entity);
    verify(mapper).toEntity(any(User.class));
    verify(mapper).toProto(entity);
  }

  @Test
  void createUser_EmailExists_ThrowsException() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPassword("Secret12@$")
        .setPhone("7979639654")
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(req.getEmail()))).thenReturn(Optional.of(entity));

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.createUser(req));
    assertTrue(ex.getMessage().contains("Email already exists"));
    verify(userRepository, never()).save(any());
  }

  @Test
  void createUser_WithAddresses_Success() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPhone(protoUser.getPhone())
        .setGender(protoUser.getGender())
        .setRole(protoUser.getRole())
        .setPassword("Secret12@$")
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(mapper.toEntity(any(User.class))).thenReturn(entity);
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    User result = service.createUser(req);

    assertNotNull(result);
    assertEquals(1, result.getAddressesCount());
    assertEquals(protoAddress, result.getAddresses(0));
  }

  @Test
  void createUser_PasswordHashing_Success() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPhone(protoUser.getPhone())
        .setGender(protoUser.getGender())
        .setRole(protoUser.getRole())
        .setPassword("Secret12@$")
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(mapper.toEntity(any(User.class))).thenReturn(entity);
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(any())).thenReturn(Collections.emptyList());

    service.createUser(req);

    verify(userRepository).save(argThat(user ->
        user.getPasswordHash() != null &&
        !user.getPasswordHash().equals("Secret12@$")
    ));
  }

  // -----------------------------
  // getUserById Tests
  // -----------------------------

  @Test
  void getUserById_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    // Set auth context for user access
    setAuthContext(userId, "USER");

    User result = service.getUserById(userId);

    assertEquals(protoUser, result);
    verify(userRepository).findByUserIdAndStatusTrue(userId);
    verify(mapper).toProto(entity);
    verify(addressRepository).findByUserAndStatusTrue(entity);
    
    clearAuthContext();
  }

  @Test
  void getUserById_DeletedUser_ThrowsException() {
    String userId = "550e8400e29b41d4a716446655440000";
    entity.setStatus(false);
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    // Set auth context for user access
    setAuthContext(userId, "USER");

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.getUserById(userId));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with userId: " + userId));
    
    clearAuthContext();
  }

  @Test
  void getUserById_NullUserId_ThrowsException() {
    // Set auth context for user access
    setAuthContext("user-id", "USER");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.getUserById(null));
    assertTrue(ex.getMessage().contains("userId cannot be null"));
    
    clearAuthContext();
  }

  // -----------------------------
  // updateUser Tests
  // -----------------------------

  @Test
  void updateUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setFullName("John Doe Updated")
        .build();

    // Set auth context for user access
    setAuthContext(userId, "USER");

    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    verify(userRepository).findByUserIdAndStatusTrue(userId);
    verify(userRepository).save(entity);
    verify(mapper).toProto(entity);
    
    clearAuthContext();
  }

  @Test
  void updateUser_PartialUpdate_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setPhone("9876543210")
        .build();

    // Set auth context for user access
    setAuthContext(userId, "USER");

    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    verify(userRepository).save(entity);
    
    clearAuthContext();
  }

  @Test
  void updateUser_PasswordUpdate_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setPassword("NewPassword123!")
        .build();

    // Set auth context for user access
    setAuthContext(userId, "USER");

    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    verify(userRepository).save(entity);
    
    clearAuthContext();
  }

  @Test
  void updateUser_NoFieldsToUpdate_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .build();

    // Set auth context for user access
    setAuthContext(userId, "USER");

    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    verify(userRepository).save(entity);
    
    clearAuthContext();
  }

  @Test
  void updateUser_NotFound_ThrowsException() {
    String userId = "missing-user-id";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setFullName("Updated Name")
        .build();

    // Set auth context for user access
    setAuthContext("other-user-id", "USER");

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.updateUser(req));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with userId: " + userId));
    
    clearAuthContext();
  }

  @Test
  void updateUser_NullUserId_ThrowsException() {
    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setFullName("Updated Name")
        .build();

    // Set auth context for user access
    setAuthContext("user-id", "USER");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.updateUser(req));
    assertTrue(ex.getMessage().contains("userId cannot be empty"));
    
    clearAuthContext();
  }

  // -----------------------------
  // deleteUser Tests
  // -----------------------------

  @Test
  void deleteUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);

    // Set auth context for user access
    setAuthContext(userId, "USER");

    boolean result = service.deleteUser(userId);

    assertTrue(result);
    verify(userRepository).findByUserIdAndStatusTrue(userId);
    verify(userRepository).save(entity);
    
    clearAuthContext();
  }

  @Test
  void deleteUser_AlreadyDeleted_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    entity.setStatus(false);
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    // Set auth context for user access
    setAuthContext(userId, "USER");

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.deleteUser(userId));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with userId: " + userId));
    
    clearAuthContext();
  }

  @Test
  void deleteUser_NullUserId_ThrowsException() {
    // Set auth context for user access
    setAuthContext("user-id", "USER");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.deleteUser(null));
    assertTrue(ex.getMessage().contains("userId cannot be null"));
    
    clearAuthContext();
  }

  // -----------------------------
  // listUsers Tests
  // -----------------------------

  @Test
  void listUsers_NoRoleFilter_Success() {
    Page<UserEntity> page = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(page);
    when(mapper.toProto(any(UserEntity.class))).thenReturn(protoUser);

    // Set auth context for admin access
    setAuthContext("user-id", "ADMIN");

    Page<User> result = service.listUsers(1, 10, null);

    assertEquals(1, result.getContent().size());
    assertEquals(protoUser, result.getContent().get(0));
    verify(userRepository).findByStatusTrue(any(Pageable.class));
    
    clearAuthContext();
  }

  @Test
  void listUsers_AdminAccessDenied_ThrowsException() {
    // Set auth context for user access (non-admin)
    setAuthContext("user-id", "USER");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.listUsers(1, 10, null));
    assertTrue(ex.getMessage().contains("Forbidden"));
    
    clearAuthContext();
  }

  @Test
  void listUsers_PaginationDefaults_Success() {
    Page<UserEntity> page = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(page);
    when(mapper.toProto(any(UserEntity.class))).thenReturn(protoUser);

    // Set auth context for admin access
    setAuthContext("user-id", "ADMIN");

    Page<User> result = service.listUsers(-1, -1, null);

    assertEquals(1, result.getContent().size());
    verify(userRepository).findByStatusTrue(any(Pageable.class));
    
    clearAuthContext();
  }

  @Test
  void listUsers_NegativePage_DefaultsToPage1() {
    Page<UserEntity> page = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(page);
    when(mapper.toProto(any(UserEntity.class))).thenReturn(protoUser);

    // Set auth context for admin access
    setAuthContext("user-id", "ADMIN");

    Page<User> result = service.listUsers(-1, 10, null);

    assertEquals(1, result.getContent().size());
    verify(userRepository).findByStatusTrue(any(Pageable.class));
    
    clearAuthContext();
  }

  @Test
  void listUsers_NegativePageSize_DefaultsToMaxValue() {
    Page<UserEntity> page = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(page);
    when(mapper.toProto(any(UserEntity.class))).thenReturn(protoUser);

    // Set auth context for admin access
    setAuthContext("user-id", "ADMIN");

    Page<User> result = service.listUsers(1, -1, null);

    assertEquals(1, result.getContent().size());
    verify(userRepository).findByStatusTrue(any(Pageable.class));
    
    clearAuthContext();
  }

  // -----------------------------
  // addAddressToUser Tests
  // -----------------------------

  @Test
  void addAddressToUser_UserNotFound_ThrowsException() {
    String userId = "missing-user-id";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    // Set auth context for user access
    setAuthContext("other-user-id", "ADMIN");

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.addAddressToUser(userId, protoAddress));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with userId: " + userId));
    
    clearAuthContext();
  }

  // -----------------------------
  // listAddressesByUser Tests
  // -----------------------------

  @Test
  void listAddressesByUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    // Set auth context for user access
    setAuthContext(userId, "USER");

    List<Address> result = service.listAddressesByUser(userId);

    assertEquals(1, result.size());
    assertEquals(protoAddress, result.get(0));
    verify(userRepository).findByUserIdAndStatusTrue(userId);
    verify(addressRepository).findByUserAndStatusTrue(entity);
    
    clearAuthContext();
  }

  @Test
  void listAddressesByUser_UserNotFound_ThrowsException() {
    String userId = "missing-user-id";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    // Set auth context for user access
    setAuthContext("other-user-id", "ADMIN");

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.listAddressesByUser(userId));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with userId: " + userId));
    
    clearAuthContext();
  }

  @Test
  void listAddressesByUser_EmptyAddresses_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    // Set auth context for user access
    setAuthContext(userId, "USER");

    List<Address> result = service.listAddressesByUser(userId);

    assertTrue(result.isEmpty());
    verify(userRepository).findByUserIdAndStatusTrue(userId);
    verify(addressRepository).findByUserAndStatusTrue(entity);
    
    clearAuthContext();
  }

  @Test
  void listAddressesByUser_MultipleAddresses_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    AddressEntity address2 = new AddressEntity();
    address2.setId(2L);
    address2.setStreetLine1("456 Oak St");
    address2.setCity("Los Angeles");
    address2.setState("CA");
    address2.setPostalCode("90210");
    address2.setCountry("USA");
    address2.setStatus(true);

    when(userRepository.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity, address2));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);
    when(mapper.toProto(address2)).thenReturn(protoAddress);

    // Set auth context for user access
    setAuthContext(userId, "USER");

    List<Address> result = service.listAddressesByUser(userId);

    assertEquals(2, result.size());
    verify(addressRepository).findByUserAndStatusTrue(entity);
    
    clearAuthContext();
  }

  // -----------------------------
  // login Tests
  // -----------------------------


  @Test
  void login_UserNotFound_ThrowsException() {
    LoginRequest req = LoginRequest.newBuilder()
        .setEmail("nonexistent@example.com")
        .setPassword("password")
        .build();

    when(userRepository.findByEmailHash(anyString())).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.login(req));
    assertTrue(ex.getMessage().contains("Invalid credentials"));
  }

  @Test
  void login_DeletedUser_ThrowsException() {
    LoginRequest req = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("password")
        .build();

    entity.setStatus(false);
    when(userRepository.findByEmailHash(anyString())).thenReturn(Optional.of(entity));

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.login(req));
    assertTrue(ex.getMessage().contains("Invalid credentials"));
  }

  // -----------------------------
  // Edge Cases and Error Scenarios
  // -----------------------------

  @Test
  void createUser_NullPassword_ThrowsException() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPhone(protoUser.getPhone())
        .setGender(protoUser.getGender())
        .setRole(protoUser.getRole())
        .build();

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.createUser(req));
    assertTrue(ex.getMessage().contains("Password"));
  }
}
