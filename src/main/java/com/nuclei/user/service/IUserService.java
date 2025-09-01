package com.nuclei.user.service;

import com.nuclei.user.v1.messages.CreateUserRequest;
import com.nuclei.user.v1.messages.UpdateUserRequest;
import com.nuclei.user.v1.messages.GetUserByIdRequest;
import com.nuclei.user.v1.messages.DeleteUserRequest;
import com.nuclei.user.v1.messages.ListUsersRequest;
import com.nuclei.user.v1.messages.AddAddressToUserRequest;
import com.nuclei.user.v1.messages.ListAddressesByUserRequest;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import org.springframework.data.domain.Page;
import java.util.List;

public interface IUserService {

  UserEntity createUser(CreateUserRequest request);

  UserEntity getUserById(GetUserByIdRequest request);

  UserEntity updateUser(UpdateUserRequest request);

  boolean deleteUser(DeleteUserRequest request);

  Page<UserEntity> listUsers(ListUsersRequest request);

  AddressEntity addAddressToUser(AddAddressToUserRequest request);

  List<AddressEntity> listAddressesByUser(ListAddressesByUserRequest request);
}