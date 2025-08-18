package com.nuclei.user.service.impl;

import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaAddressRepository;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.v1.messages.CreateUserRequest;
import com.nuclei.user.v1.messages.Gender;
import com.nuclei.user.v1.messages.UpdateUserRequest;
import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

  @Mock
  private JpaUserRepository userRepository;

  @Mock
  private JpaAddressRepository addressRepository;

  @Mock
  private UserProtoMapper mapper;

  private UserServiceImpl service;

  private User protoUser;
  private UserEntity entity;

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
  }

  // -----------------------------
  // createUser
  // -----------------------------

  @Test
  void createUser_Success() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPhone(protoUser.getPhone())
        .setGender(protoUser.getGender())
        .setRole(protoUser.getRole())
        .setPassword("secret")
        .build();

    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.empty());
    when(mapper.toEntity(any(User.class))).thenReturn(entity);
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(any())).thenReturn(Collections.emptyList());

    User result = service.createUser(req);

    assertNotNull(result);
    assertEquals(protoUser, result);
    verify(userRepository).findByEmail(req.getEmail());
    verify(userRepository).save(entity);
  }

  @Test
  void createUser_EmailExists_ThrowsException() {
    CreateUserRequest req = CreateUserRequest.newBuilder()
        .setFullName(protoUser.getFullName())
        .setEmail(protoUser.getEmail())
        .setPassword("secret")
        .build();
    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.of(entity));

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
        () -> service.createUser(req));

    assertTrue(ex.getMessage().contains("Email already exists"));
    verify(userRepository, never()).save(any());
  }

  // -----------------------------
  // getUserById
  // -----------------------------

  @Test
  void getUserById_Success() {
    when(userRepository.findByIdAndStatusTrue(1L)).thenReturn(Optional.of(entity));
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    User result = service.getUserById("1");

    assertEquals(protoUser, result);
  }

  @Test
  void getUserById_NotFound_ThrowsException() {
    when(userRepository.findByIdAndStatusTrue(1L)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.getUserById("1"));
  }

  // -----------------------------
  // updateUser
  // -----------------------------

  @Test
  void updateUser_Success() {
    when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
    when(userRepository.save(any(UserEntity.class))).thenReturn(entity);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    UpdateUserRequest req = UpdateUserRequest.newBuilder().setId("1").setFullName("John Doe").build();
    User result = service.updateUser(req);

    assertEquals(protoUser, result);
    assertEquals("John Doe", entity.getFullName());
  }

  @Test
  void updateUser_NotFound_ThrowsException() {
    when(userRepository.findById(1L)).thenReturn(Optional.empty());

    UpdateUserRequest req = UpdateUserRequest.newBuilder().setId("1").build();
    assertThrows(NotFoundException.class, () -> service.updateUser(req));
  }

  // -----------------------------
  // deleteUser
  // -----------------------------

  @Test
  void deleteUser_Success() {
    when(userRepository.findById(1L)).thenReturn(Optional.of(entity));

    boolean result = service.deleteUser("1");

    assertTrue(result);
    assertFalse(entity.isStatus());
    verify(userRepository).save(entity);
  }

  @Test
  void deleteUser_NotFound_ThrowsException() {
    when(userRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> service.deleteUser("1"));
  }

  // -----------------------------
  // listUsers
  // -----------------------------

  @Test
  void listUsers_NoRoleFilter() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByStatusTrue(any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    Page<User> result = service.listUsers(1, 10, null, com.nuclei.user.util.JwtUtil.generateToken("a@b.com", "ADMIN"));

    assertEquals(1, result.getTotalElements());
    assertEquals(protoUser, result.getContent().get(0));
  }

  @Test
  void listUsers_WithRoleFilter() {
    Page<UserEntity> pageEntities = new PageImpl<>(List.of(entity));
    when(userRepository.findByRoleAndStatusTrue(eq("ADMIN"), any(Pageable.class))).thenReturn(pageEntities);
    when(mapper.toProto(entity)).thenReturn(protoUser);
    when(addressRepository.findByUserAndStatusTrue(entity)).thenReturn(Collections.emptyList());

    Page<User> result = service.listUsers(1, 10, "ADMIN", com.nuclei.user.util.JwtUtil.generateToken("a@b.com", "SUPER_ADMIN"));

    assertEquals(1, result.getTotalElements());
    assertEquals(protoUser, result.getContent().get(0));
  }
}
