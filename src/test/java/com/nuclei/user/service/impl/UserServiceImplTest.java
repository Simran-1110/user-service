package com.nuclei.user.service.impl;

import com.nuclei.user.mapper.UserProtoMapper;
import com.nuclei.user.repository.JpaUserRepository;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.v1.messages.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

  @Mock JpaUserRepository repo;
  @InjectMocks UserServiceImpl service;
  @Spy UserProtoMapper mapper = UserProtoMapper.INSTANCE;

  @BeforeEach
  void init() {
    MockitoAnnotations.openMocks(this);
  }

  @Test
  void createUser_success() {
    User req = User.newBuilder()
        .setFullName("John Doe")
        .setEmail("john@example.com")
        .setPhone("123")
        .setGender(com.nuclei.user.v1.messages.Gender.MALE)
        .setRole(com.nuclei.user.v1.messages.UserRole.USER)
        .build();
    when(repo.findByEmail("john@example.com")).thenReturn(Optional.empty());
    when(repo.save(any(UserEntity.class))).thenAnswer(i -> {
      UserEntity e = i.getArgument(0);
      e.setId(1L);
      return e;
    });

    User created = service.createUser(req);

    assertThat(created.getId()).isNotBlank();
    assertThat(created.getEmail()).isEqualTo("john@example.com");
    verify(repo, times(1)).save(any(UserEntity.class));
  }

  @Test
  void listUsers() {
    UserEntity e = UserEntity.builder().id(1L).fullName("A").email("a@a").role("USER").build();
    Page<UserEntity> page = new PageImpl<>(List.of(e));
    when(repo.findAll(PageRequest.of(0, 10))).thenReturn(page);
    var result = service.listUsers(null, PageRequest.of(0, 10));
    assertThat(result.getTotalElements()).isEqualTo(1);
  }
}
