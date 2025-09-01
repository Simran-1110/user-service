package com.nuclei.user.mapper.impl;

import com.nuclei.user.mapper.UserResponseMapper;
import com.nuclei.user.v1.messages.*;
import org.springframework.data.domain.Page;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Implementation of UserResponseMapper for building gRPC response objects
 */
@Component
public class UserResponseMapperImpl implements UserResponseMapper {

    @Override
    public CreateUserResponse toCreateUserResponse(User user) {
        return CreateUserResponse.newBuilder()
                .setUser(user)
                .build();
    }

    @Override
    public GetUserByIdResponse toGetUserByIdResponse(User user) {
        return GetUserByIdResponse.newBuilder()
                .setUser(user)
                .build();
    }

    @Override
    public UpdateUserResponse toUpdateUserResponse(User user) {
        return UpdateUserResponse.newBuilder()
                .setUser(user)
                .build();
    }

    @Override
    public DeleteUserResponse toDeleteUserResponse(boolean success) {
        return DeleteUserResponse.newBuilder()
                .setSuccess(success)
                .build();
    }

    @Override
    public ListUsersResponse toListUsersResponse(Page<User> pageResult, int requestedPage, int requestedPageSize) {
        return ListUsersResponse.newBuilder()
                .setTotal((int) pageResult.getTotalElements())
                .setPage(Math.max(requestedPage, 1))
                .setPageSize(requestedPageSize > 0 ? requestedPageSize : 20)
                .addAllUsers(pageResult.getContent())
                .build();
    }

    @Override
    public AddAddressToUserResponse toAddAddressToUserResponse(Address address) {
        return AddAddressToUserResponse.newBuilder()
                .setAddress(address)
                .build();
    }

    @Override
    public ListAddressesByUserResponse toListAddressesByUserResponse(List<Address> addresses) {
        return ListAddressesByUserResponse.newBuilder()
                .addAllAddresses(addresses)
                .build();
    }
}