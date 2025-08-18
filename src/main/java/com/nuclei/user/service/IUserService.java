package com.nuclei.user.service;

import com.nuclei.user.v1.messages.User;
import com.nuclei.user.v1.messages.Address;
import com.nuclei.user.v1.messages.LoginRequest;
import com.nuclei.user.v1.messages.LoginResponse;
import com.nuclei.user.v1.messages.CreateUserRequest;
import com.nuclei.user.v1.messages.UpdateUserRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IUserService {

  User createUser(CreateUserRequest request);

  User getUserById(String id);

  User updateUser(UpdateUserRequest request);

  boolean deleteUser(String id);

  Page<User> listUsers(int page, int pageSize, String roleFilter, String accessToken);

  Address addAddressToUser(String userId, Address address);

  java.util.List<Address> listAddressesByUser(String userId);

  LoginResponse login(LoginRequest request);
}
