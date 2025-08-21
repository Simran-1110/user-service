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
import org.mockito.*;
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
    MockitoAnnotations.openMocks(this);
    service = new UserServiceImpl(userRepository, addressRepository, mapper);

    protoUser = User.newBuilder()
        .setId("1")
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("1234567890")
        .setGender(Gender.MALE)
        .setRole(UserRole.ADMIN)
        .build();

    entity = new UserEntity();
    entity.setId(1L);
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
        .setPassword("SEcret12@$")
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
        !user.getPasswordHash().equals("Secret12@$") &&
        PasswordHashUtil.matches("Secret12@$", user.getPasswordHash())
    ));
  }

  // -----------------------------
  // getUserById Tests
  // -----------------------------

  @Test
  void getUserById_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    User result = service.getUserById(email);

    assertEquals(protoUser, result);
    verify(userRepository).findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email));
    verify(mapper).toProto(entity);
  }

  @Test
  void getUserById_NotFound_ThrowsException() {
    String email = "missing@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.getUserById(email));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with email_id: " + email));
  }

  @Test
  void getUserById_DeletedUser_ThrowsException() {
    String email = "deleted@example.com";
    UserEntity deletedEntity = new UserEntity();
    deletedEntity.setStatus(false);
    
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.getUserById(email));
  }

  // -----------------------------
  // updateUser Tests
  // -----------------------------

  @Test
  void updateUser_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setEmailId(email)
        .setFullName("John Doe Updated")
        .build();

    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    assertEquals("John Doe Updated", entity.getFullName());
    verify(userRepository).save(entity);
  }

  @Test
  void updateUser_NotFound_ThrowsException() {
    String email = "missing@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    UpdateUserRequest req = UpdateUserRequest.newBuilder().setEmailId(email).build();
    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.updateUser(req));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with email_id: " + email));
  }

  @Test
  void updateUser_PartialUpdate_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setEmailId(email)
        .setPhone("9876543210")
        .setGender(Gender.FEMALE)
        .build();

    service.updateUser(req);

    assertEquals("9876543210", entity.getPhone());
    assertEquals("FEMALE", entity.getGender());
    verify(userRepository).save(entity);
  }

  @Test
  void updateUser_PasswordUpdate_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setEmailId(email)
        .setPassword("NewPassword123!")
        .build();

    service.updateUser(req);

    verify(userRepository).save(argThat(user -> 
        user.getPasswordHash() != null && 
        PasswordHashUtil.matches("NewPassword123!", user.getPasswordHash())
    ));
  }

  @Test
  void updateUser_NoFieldsToUpdate_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder()
        .setEmailId(email)
        .build();

    User result = service.updateUser(req);

    assertNotNull(result);
    verify(userRepository).save(entity);
  }

  // -----------------------------
  // deleteUser Tests
  // -----------------------------

  @Test
  void deleteUser_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);

    boolean result = service.deleteUser(email);

    assertTrue(result);
    assertFalse(entity.isStatus());
    verify(userRepository).save(entity);
  }

  @Test
  void deleteUser_NotFound_ThrowsException() {
    String email = "missing@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.deleteUser(email));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with email_id: " + email));
  }

  @Test
  void deleteUser_AlreadyDeleted_Success() {
    String email = "deleted@example.com";
    UserEntity deletedEntity = new UserEntity();
    deletedEntity.setStatus(false);
    
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(deletedEntity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(deletedEntity);

    boolean result = service.deleteUser(email);

    assertTrue(result);
    assertFalse(deletedEntity.isStatus());
    verify(userRepository).save(deletedEntity);
  }

  // -----------------------------
  // listUsers Tests
  // -----------------------------

  @Test
  void listUsers_NoRoleFilter_Success() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("valid.token")).thenReturn(false);
      Page<User> result = service.listUsers(1, 10, null, "valid.token");
      
      assertEquals(1, result.getTotalElements());
      assertEquals(protoUser, result.getContent().get(0));
      verify(userRepository).findByStatusTrue(any(Pageable.class));
    }
  }

  @Test
  void listUsers_AdminAccessDenied_ThrowsException() {
    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("admin.token")).thenReturn(true);
      
      IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, 
          () -> service.listUsers(1, 10, null, "admin.token"));
      assertEquals("Forbidden", ex.getMessage());
    }
  }

  @Test
  void listUsers_PaginationDefaults_Success() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("valid.token")).thenReturn(false);
      Page<User> result = service.listUsers(0, 0, null, "valid.token");
      
      assertEquals(1, result.getTotalElements());
      verify(userRepository).findByStatusTrue(PageRequest.of(0, Integer.MAX_VALUE));
    }
  }

  @Test
  void listUsers_WithAddresses_Success() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("valid.token")).thenReturn(false);
      Page<User> result = service.listUsers(1, 10, null, "valid.token");
      
      assertEquals(1, result.getTotalElements());
      User user = result.getContent().get(0);
      assertEquals(1, user.getAddressesCount());
      assertEquals(protoAddress, user.getAddresses(0));
    }
  }

  // -----------------------------
  // addAddressToUser Tests
  // -----------------------------

  @Test
  void addAddressToUser_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(mapper.toEntity(protoAddress)).thenReturn(addressEntity);
    when(addressRepository.save(any(AddressEntity.class))).thenReturn(addressEntity);
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    Address result = service.addAddressToUser(email, protoAddress);

    assertNotNull(result);
    assertEquals(protoAddress, result);
    assertEquals(entity, addressEntity.getUser());
    verify(userRepository).findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email));
    verify(addressRepository).save(addressEntity);
  }

  @Test
  void addAddressToUser_UserNotFound_ThrowsException() {
    String email = "missing@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, 
        () -> service.addAddressToUser(email, protoAddress));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with email_id: " + email));
  }

  @Test
  void addAddressToUser_AddressMapping_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(mapper.toEntity(protoAddress)).thenReturn(addressEntity);
    when(addressRepository.save(any(AddressEntity.class))).thenReturn(addressEntity);
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    service.addAddressToUser(email, protoAddress);

    verify(mapper).toEntity(protoAddress);
    verify(mapper).toProto(addressEntity);
  }

  // -----------------------------
  // listAddressesByUser Tests
  // -----------------------------

  @Test
  void listAddressesByUser_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);

    List<Address> result = service.listAddressesByUser(email);

    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals(protoAddress, result.get(0));
    verify(userRepository).findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email));
    verify(addressRepository).findByUserAndStatusTrue(entity);
  }

  @Test
  void listAddressesByUser_UserNotFound_ThrowsException() {
    String email = "missing@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, 
        () -> service.listAddressesByUser(email));
    assertTrue(ex.getMessage().contains("User not found or has been deleted with email_id: " + email));
  }

  @Test
  void listAddressesByUser_EmptyAddresses_Success() {
    String email = "john@example.com";
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    List<Address> result = service.listAddressesByUser(email);

    assertNotNull(result);
    assertTrue(result.isEmpty());
  }

  @Test
  void listAddressesByUser_MultipleAddresses_Success() {
    String email = "john@example.com";
    AddressEntity addressEntity2 = new AddressEntity();
    addressEntity2.setId(2L);
    addressEntity2.setStreetLine1("456 Oak St");
    
    when(userRepository.findByEmailHashAndStatusTrue(HashUtil.sha256Hex(email))).thenReturn(Optional.of(entity));
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity, addressEntity2));
    when(mapper.toProto(addressEntity)).thenReturn(protoAddress);
    when(mapper.toProto(addressEntity2)).thenReturn(protoAddress);

    List<Address> result = service.listAddressesByUser(email);

    assertEquals(2, result.size());
  }

  // -----------------------------
  // login Tests
  // -----------------------------

  @Test
  void login_Success() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("Secret12@$")
        .build();

    entity.setPasswordHash(PasswordHashUtil.hashPassword("Secret12@$"));
    when(userRepository.findByEmailHash(HashUtil.sha256Hex(request.getEmail()))).thenReturn(Optional.of(entity));

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.generateToken("john@example.com", "ADMIN")).thenReturn("jwt.token.here");
      
      LoginResponse result = service.login(request);

      assertNotNull(result);
      assertEquals("jwt.token.here", result.getAccessToken());
      verify(userRepository).findByEmailHash(HashUtil.sha256Hex(request.getEmail()));
    }
  }

  @Test
  void login_UserNotFound_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("missing@example.com")
        .setPassword("Secret12@$")
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(request.getEmail()))).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.login(request));
    assertEquals("Invalid credentials", ex.getMessage());
  }

  @Test
  void login_InvalidPassword_ThrowsException() {
    LoginRequest request = LoginRequest.newBuilder()
        .setEmail("john@example.com")
        .setPassword("WrongPassword")
        .build();

    entity.setPasswordHash(PasswordHashUtil.hashPassword("Secret12@$"));
    when(userRepository.findByEmailHash(HashUtil.sha256Hex(request.getEmail()))).thenReturn(Optional.of(entity));

    NotFoundException ex = assertThrows(NotFoundException.class, () -> service.login(request));
    assertEquals("Invalid credentials", ex.getMessage());
  }

  // -----------------------------
  // Edge Cases and Error Scenarios
  // -----------------------------

  @Test
  void createUser_NullPassword_ThrowsException() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .build();

    when(userRepository.findByEmailHash(HashUtil.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(mapper.toEntity(any(User.class))).thenReturn(entity);

    assertThrows(IllegalArgumentException.class, () -> service.createUser(req));
  }


  @Test
  void listUsers_NegativePage_DefaultsToPage1() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("valid.token")).thenReturn(false);
      service.listUsers(-1, 10, null, "valid.token");
      
      verify(userRepository).findByStatusTrue(PageRequest.of(0, 10));
    }
  }

  @Test
  void listUsers_NegativePageSize_DefaultsToMaxValue() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    try (MockedStatic<JwtUtil> jwt = Mockito.mockStatic(JwtUtil.class)) {
      jwt.when(() -> JwtUtil.isAdminOrSuperAdmin("valid.token")).thenReturn(false);
      service.listUsers(1, -5, null, "valid.token");
      
      verify(userRepository).findByStatusTrue(PageRequest.of(0, Integer.MAX_VALUE));
    }
  }
}
