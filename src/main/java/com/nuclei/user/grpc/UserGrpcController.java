package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.exception.SecurityException;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.service.ILoginService;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.entity.AddressEntity;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;

import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import com.nuclei.user.mapper.UserResponseMapper;
import com.nuclei.user.mapper.UserProtoMapper;

@Slf4j
@GrpcService
public class UserGrpcController extends UserServiceGrpc.UserServiceImplBase {

  private final IUserService userService;
  private final ILoginService loginService;
  private final UserResponseMapper responseMapper;
  private final UserProtoMapper protoMapper;

  public UserGrpcController(
      final IUserService userService,
      final ILoginService loginService,
      final UserResponseMapper responseMapper,
      final UserProtoMapper protoMapper
  ) {
    this.userService = userService;
    this.loginService = loginService;
    this.responseMapper = responseMapper;
    this.protoMapper = protoMapper;
  }

  @Override
  public void createUser(
      final CreateUserRequest request,
      final StreamObserver<CreateUserResponse> responseObserver
  ) {
    try {
      final UserEntity createdEntity = userService.createUser(request);
      final User created = protoMapper.userToProtoWithAddresses(createdEntity);
      responseObserver.onNext(responseMapper.toCreateUserResponse(created));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in createUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in createUser", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to create user: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void getUserById(
      final GetUserByIdRequest request,
      final StreamObserver<GetUserByIdResponse> responseObserver
  ) {
    try {
      final UserEntity userEntity = userService.getUserById(request);
      log.debug("getUserById: userId={}", request.getUserId());
      
      final User user = protoMapper.userToProtoWithAddresses(userEntity);
      responseObserver.onNext(responseMapper.toGetUserByIdResponse(user));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in getUserById: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in getUserById: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException nfe) {
      log.warn("User not found: {}", nfe.getMessage());
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in getUserById", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to retrieve user: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void updateUser(
      final UpdateUserRequest request,
      final StreamObserver<UpdateUserResponse> responseObserver
  ) {
    try {
      final UserEntity updatedEntity = userService.updateUser(request);
      
      final User updated = protoMapper.userToProtoWithAddresses(updatedEntity);
      responseObserver.onNext(responseMapper.toUpdateUserResponse(updated));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in updateUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in updateUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException nfe) {
      log.warn("User not found for update: {}", nfe.getMessage());
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in updateUser", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to update user: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void deleteUser(
      final DeleteUserRequest request,
      final StreamObserver<DeleteUserResponse> responseObserver
  ) {
    try {
      final boolean ok = userService.deleteUser(request);
      responseObserver.onNext(responseMapper.toDeleteUserResponse(ok));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in deleteUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in deleteUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException ex) {
      log.warn("User not found for deletion: {}", ex.getMessage());
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in deleteUser", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to delete user: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void listUsers(
      final ListUsersRequest request,
      final StreamObserver<ListUsersResponse> responseObserver
  ) {
    try {
      final Page<UserEntity> userEntities = userService.listUsers(request);
      final Page<User> users = userEntities.map(protoMapper::userToProtoWithAddresses);

      responseObserver.onNext(responseMapper.toListUsersResponse(users, request.getPage(), request.getPageSize()));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in listUsers: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in listUsers: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in listUsers", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to list users: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void addAddressToUser(
      final AddAddressToUserRequest request,
      final StreamObserver<AddAddressToUserResponse> responseObserver
  ) {
    try {
      final AddressEntity addressEntity = userService.addAddressToUser(request);
      final Address address = protoMapper.toProto(addressEntity);
      responseObserver.onNext(responseMapper.toAddAddressToUserResponse(address));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in addAddressToUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in addAddressToUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException nfe) {
      log.warn("User not found for address addition: {}", nfe.getMessage());
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in addAddressToUser", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to add address: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void listAddressesByUser(
      final ListAddressesByUserRequest request,
      final StreamObserver<ListAddressesByUserResponse> responseObserver
  ) {
    try {
      final List<AddressEntity> addressEntities = userService.listAddressesByUser(request);
      final List<Address> addresses = addressEntities.stream()
          .map(protoMapper::toProto)
          .collect(Collectors.toList());
      responseObserver.onNext(responseMapper.toListAddressesByUserResponse(addresses));
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in listAddressesByUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (SecurityException ex) {
      log.warn("Security error in listAddressesByUser: {}", ex.getMessage());
      responseObserver.onError(
          Status.PERMISSION_DENIED.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException nfe) {
      log.warn("User not found for address listing: {}", nfe.getMessage());
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in listAddressesByUser", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Failed to list addresses: " + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void login(
      final LoginRequest request,
      final StreamObserver<LoginResponse> responseObserver
  ) {
    try {
      final LoginResponse response = loginService.login(request);
      responseObserver.onNext(response);
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      log.warn("Validation error in login: {}", ex.getMessage());
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (NotFoundException ex) {
      log.warn("Authentication failed: {}", ex.getMessage());
      responseObserver.onError(
          Status.UNAUTHENTICATED.withDescription("Invalid credentials: " + ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      log.error("Unexpected error in login", ex);
      responseObserver.onError(
          Status.INTERNAL.withDescription("Login failed: " + ex.getMessage()).asRuntimeException()
      );
    }
  }
}
