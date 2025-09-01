package com.nuclei.user.mapper;

import com.nuclei.user.v1.messages.*;
import org.springframework.data.domain.Page;
import java.util.List;

/**
 * Mapper for building gRPC response objects from service layer results
 */
public interface UserResponseMapper {

    /**
     * Map service layer user to CreateUserResponse
     */
    CreateUserResponse toCreateUserResponse(User user);

    /**
     * Map service layer user to GetUserByIdResponse
     */
    GetUserByIdResponse toGetUserByIdResponse(User user);

    /**
     * Map service layer user to UpdateUserResponse
     */
    UpdateUserResponse toUpdateUserResponse(User user);

    /**
     * Map service layer result to DeleteUserResponse
     */
    DeleteUserResponse toDeleteUserResponse(boolean success);

    /**
     * Map service layer page result to ListUsersResponse
     */
    ListUsersResponse toListUsersResponse(Page<User> pageResult, int requestedPage, int requestedPageSize);

    /**
     * Map service layer address to AddAddressToUserResponse
     */
    AddAddressToUserResponse toAddAddressToUserResponse(Address address);

    /**
     * Map service layer address list to ListAddressesByUserResponse
     */
    ListAddressesByUserResponse toListAddressesByUserResponse(List<Address> addresses);

}
