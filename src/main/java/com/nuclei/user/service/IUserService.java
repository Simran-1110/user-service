package com.nuclei.user.service;

import com.nuclei.user.v1.messages.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IUserService {

  User createUser(User user);

  User getUserById(String id);

  User updateUser(String id, User user);

  boolean deleteUser(String id);

  Page<User> listUsers(String roleFilter, Pageable pageable);
}
