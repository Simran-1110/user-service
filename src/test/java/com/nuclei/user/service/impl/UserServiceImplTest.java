package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.dao.IUserDao;
import com.nuclei.user.dao.IAddressDao;
import com.nuclei.user.service.IAuthenticationService;
import com.nuclei.user.service.ICacheService;
import com.nuclei.user.util.SecurityUtils;
import com.nuclei.user.util.CacheKeyUtil;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.v1.messages.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

  @Mock private IUserDao userDao;
  @Mock private IAddressDao addressDao;
  @Mock private ICacheService cacheService;
  @Mock private IAuthenticationService authService;
  @Mock private UserProtoMapper protoMapper;
  @Mock private CacheKeyUtil cacheKeyUtil;

  private UserServiceImpl service;

  private User protoUser;
  private UserEntity entity;
  private Address protoAddress;
  private AddressEntity addressEntity;

  @BeforeEach
  void setUp() {
    service = new UserServiceImpl(userDao, addressDao, cacheService, authService, protoMapper, cacheKeyUtil);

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

    when(userDao.findByEmailHash(SecurityUtils.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(protoMapper.toEntity(req)).thenReturn(entity);
    when(userDao.generateUserId()).thenReturn("550e8400e29b41d4a716446655440000");
    when(userDao.save(any(UserEntity.class))).thenReturn(entity);
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UserEntity result = service.createUser(req);

    assertNotNull(result);
    assertEquals(entity, result);
    verify(userDao).findByEmailHash(SecurityUtils.sha256Hex(req.getEmail()));
    verify(userDao).save(entity);
    verify(protoMapper).toEntity(req);
    verify(cacheService).cacheUser(entity.getUserId(), entity);
  }

  @Test
  void createUser_EmailExists_ThrowsException() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPassword("Secret12@$")
        .setPhone("7979639654")
        .build();

    when(userDao.findByEmailHash(SecurityUtils.sha256Hex(req.getEmail()))).thenReturn(Optional.of(entity));

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.createUser(req));
    assertTrue(ex.getMessage().contains("Email already exists"));
    verify(userDao, never()).save(any());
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

    when(userDao.findByEmailHash(SecurityUtils.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(protoMapper.toEntity(req)).thenReturn(entity);
    when(userDao.generateUserId()).thenReturn("550e8400e29b41d4a716446655440000");
    when(userDao.save(any(UserEntity.class))).thenReturn(entity);
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));

    UserEntity result = service.createUser(req);

    assertNotNull(result);
    assertEquals(entity, result);
    verify(userDao).save(entity);
    verify(cacheService).cacheUser(entity.getUserId(), entity);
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

    when(userDao.findByEmailHash(SecurityUtils.sha256Hex(req.getEmail()))).thenReturn(Optional.empty());
    when(protoMapper.toEntity(req)).thenReturn(entity);
    when(userDao.generateUserId()).thenReturn("550e8400e29b41d4a716446655440000");
    when(userDao.save(any(UserEntity.class))).thenReturn(entity);
    when(addressDao.findByUserAndStatusTrue(any())).thenReturn(Collections.emptyList());

    service.createUser(req);

    verify(userDao).save(argThat(user ->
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
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId(userId).build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(cacheService.getCachedUser(userId)).thenReturn(null);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UserEntity result = service.getUserById(request);

    assertNotNull(result);
    assertEquals(entity, result);
    verify(authService).authorizeUserAccess(userId);
    verify(cacheService).getCachedUser(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(cacheService).cacheUser(userId, entity);
  }

  @Test
  void getUserById_CachedUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId(userId).build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(cacheService.getCachedUser(userId)).thenReturn(entity);

    UserEntity result = service.getUserById(request);

    assertNotNull(result);
    assertEquals(entity, result);
    verify(authService).authorizeUserAccess(userId);
    verify(cacheService).getCachedUser(userId);
    verify(userDao, never()).findByUserIdAndStatusTrue(any());
  }

  @Test
  void getUserById_NotFound() {
    String userId = "missing-user-id";
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId(userId).build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(cacheService.getCachedUser(userId)).thenReturn(null);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());
    when(userDao.findByUserId(userId)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.getUserById(request));
    verify(authService).authorizeUserAccess(userId);
    verify(cacheService).getCachedUser(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao).findByUserId(userId);
  }

  @Test
  void getUserById_EmptyUserId_ThrowsException() {
    // Create a request with empty userId
    GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId("").build();

    // The service will call authService.authorizeUserAccess with empty string, which might throw an exception
    // We need to mock this behavior
    doThrow(new SecurityException("Invalid user")).when(authService).authorizeUserAccess("");

    assertThrows(SecurityException.class, () -> service.getUserById(request));
    verify(authService).authorizeUserAccess("");
    verify(cacheService, never()).getCachedUser(any());
    verify(userDao, never()).findByUserIdAndStatusTrue(any());
  }

  // -----------------------------
  // updateUser Tests
  // -----------------------------

  @Test
  void updateUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setFullName("Updated Name")
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userDao.save(entity)).thenReturn(entity);
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UserEntity result = service.updateUser(request);

    assertNotNull(result);
    assertEquals(entity, result);
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao).save(entity);
    verify(cacheService).cacheUser(userId, entity);
    verify(cacheService).invalidateUserListCaches();
  }

  @Test
  void updateUser_NotFound() {
    String userId = "missing-user-id";
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setUserId(userId)
        .setFullName("Updated Name")
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());
    when(userDao.findByUserId(userId)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.updateUser(request));
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao).findByUserId(userId);
    verify(userDao, never()).save(any());
  }

  // -----------------------------
  // deleteUser Tests
  // -----------------------------

  @Test
  void deleteUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    DeleteUserRequest request = DeleteUserRequest.newBuilder().setUserId(userId).build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(userDao.save(entity)).thenReturn(entity);

    boolean result = service.deleteUser(request);

    assertTrue(result);
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao).save(entity);
    verify(cacheService).invalidateAllCachesForUser(userId);
  }

  @Test
  void deleteUser_NotFound() {
    String userId = "missing-user-id";
    DeleteUserRequest request = DeleteUserRequest.newBuilder().setUserId(userId).build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.deleteUser(request));
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao, never()).save(any());
  }

  // -----------------------------
  // listUsers Tests
  // -----------------------------

  @Test
  void listUsers_Success() {
    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setPage(1)
        .setPageSize(10)
        .setRoleFilter(UserRole.ADMIN)
        .build();

    Page<UserEntity> userPage = new PageImpl<>(List.of(entity));
    
    when(authService.isAdmin()).thenReturn(true);
    when(cacheService.getCachedUserList(anyString(), eq(1), eq(10), eq("ADMIN"))).thenReturn(null);
    when(userDao.findByRoleAndStatusTrue("ADMIN", PageRequest.of(1, 10))).thenReturn(userPage);
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    Page<UserEntity> result = service.listUsers(request);

    assertNotNull(result);
    assertEquals(1, result.getContent().size());
    assertEquals(entity, result.getContent().get(0));
    verify(authService).isAdmin();
    verify(cacheService).getCachedUserList(anyString(), eq(1), eq(10), eq("ADMIN"));
    verify(userDao).findByRoleAndStatusTrue("ADMIN", PageRequest.of(1, 10));
    verify(cacheService).cacheUserList(anyString(), any(Page.class));
  }

  @Test
  void listUsers_NoRoleFilter_Success() {
    ListUsersRequest request = ListUsersRequest.newBuilder()
        .setPage(1)
        .setPageSize(10)
        .build();

    Page<UserEntity> userPage = new PageImpl<>(List.of(entity));
    
    when(authService.isAdmin()).thenReturn(true);
    when(cacheService.getCachedUserList(anyString(), eq(1), eq(10), eq(null))).thenReturn(null);
    when(userDao.findByStatusTrue(PageRequest.of(1, 10))).thenReturn(userPage);
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    Page<UserEntity> result = service.listUsers(request);

    assertNotNull(result);
    assertEquals(1, result.getContent().size());
    assertEquals(entity, result.getContent().get(0));
    verify(authService).isAdmin();
    verify(cacheService).getCachedUserList(anyString(), eq(1), eq(10), eq(null));
    verify(userDao).findByStatusTrue(PageRequest.of(1, 10));
    verify(cacheService).cacheUserList(anyString(), any(Page.class));
  }

  // -----------------------------
  // addAddressToUser Tests
  // -----------------------------

  @Test
  void addAddressToUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setUserId(userId)
        .setAddress(protoAddress)
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(protoMapper.toEntity(protoAddress)).thenReturn(addressEntity);
    when(addressDao.save(addressEntity)).thenReturn(addressEntity);

    AddressEntity result = service.addAddressToUser(request);

    assertNotNull(result);
    assertEquals(addressEntity, result);
    assertEquals(entity, addressEntity.getUser());
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(protoMapper).toEntity(protoAddress);
    verify(addressDao).save(addressEntity);
    verify(cacheService).invalidateAllCachesForUser(userId);
  }

  @Test
  void addAddressToUser_UserNotFound() {
    String userId = "missing-user-id";
    AddAddressToUserRequest request = AddAddressToUserRequest.newBuilder()
        .setUserId(userId)
        .setAddress(protoAddress)
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.addAddressToUser(request));
    verify(authService).authorizeUserAccess(userId);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(addressDao, never()).save(any());
  }

  // -----------------------------
  // listAddressesByUser Tests
  // -----------------------------

  @Test
  void listAddressesByUser_Success() {
    String userId = "550e8400e29b41d4a716446655440000";
    String cacheKey = "addresses:user:" + userId;
    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setUserId(userId)
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(cacheKeyUtil.buildAddressListCacheKey(userId)).thenReturn(cacheKey);
    when(cacheService.getCachedAddressList(cacheKey)).thenReturn(null);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.of(entity));
    when(addressDao.findByUserAndStatusTrue(entity)).thenReturn(List.of(addressEntity));

    List<AddressEntity> result = service.listAddressesByUser(request);

    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals(addressEntity, result.get(0));
    verify(authService).authorizeUserAccess(userId);
    verify(cacheKeyUtil).buildAddressListCacheKey(userId);
    verify(cacheService).getCachedAddressList(cacheKey);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(addressDao).findByUserAndStatusTrue(entity);
    verify(cacheService).cacheAddressList(cacheKey, List.of(addressEntity));
  }

  @Test
  void listAddressesByUser_UserNotFound() {
    String userId = "missing-user-id";
    String cacheKey = "addresses:user:" + userId;
    ListAddressesByUserRequest request = ListAddressesByUserRequest.newBuilder()
        .setUserId(userId)
        .build();

    doNothing().when(authService).authorizeUserAccess(userId);
    when(cacheKeyUtil.buildAddressListCacheKey(userId)).thenReturn(cacheKey);
    when(cacheService.getCachedAddressList(cacheKey)).thenReturn(null);
    when(userDao.findByUserIdAndStatusTrue(userId)).thenReturn(Optional.empty());
    when(userDao.findByUserId(userId)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.listAddressesByUser(request));
    verify(authService).authorizeUserAccess(userId);
    verify(cacheKeyUtil).buildAddressListCacheKey(userId);
    verify(cacheService).getCachedAddressList(cacheKey);
    verify(userDao).findByUserIdAndStatusTrue(userId);
    verify(userDao).findByUserId(userId);
    verify(addressDao, never()).findByUserAndStatusTrue(any());
  }
}
