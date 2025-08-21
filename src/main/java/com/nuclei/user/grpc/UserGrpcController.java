package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.util.UserAuthorizationUtil;
import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@Slf4j
@GrpcService
public class UserGrpcController extends UserServiceGrpc.UserServiceImplBase {

  private final IUserService IUserService;
  private final UserAuthorizationUtil authorizationUtil;

  public UserGrpcController(
      final IUserService IUserService,
      final UserAuthorizationUtil authorizationUtil
  ) {

    this.IUserService = IUserService;
    this.authorizationUtil = authorizationUtil;
  }

  @Override
  public void createUser(
      final CreateUserRequest request,
      final StreamObserver<CreateUserResponse> responseObserver
  ) {
    try {
      final User created = IUserService.createUser(request);
      responseObserver.onNext(CreateUserResponse.newBuilder().setUser(created).build());
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void getUserById(
      final GetUserByIdRequest request,
      final StreamObserver<GetUserByIdResponse> responseObserver
  ) {
    try {

      final User user = IUserService.getUserById(request.getEmail());
      log.info("getUserById: {}", user);
      authorizationUtil.authorize(user);
      responseObserver.onNext(GetUserByIdResponse.newBuilder().setUser(user).build());
      responseObserver.onCompleted();
    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void updateUser(
      final UpdateUserRequest request,
      final StreamObserver<UpdateUserResponse> responseObserver
  ) {
    try {
      final User updated = IUserService.updateUser(request);

      responseObserver.onNext(UpdateUserResponse.newBuilder().setUser(updated).build());
      responseObserver.onCompleted();

    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }


  @Override
  public void deleteUser(
      final DeleteUserRequest request,
      final StreamObserver<DeleteUserResponse> responseObserver
  ) {
    try {
      final boolean ok = IUserService.deleteUser(request.getEmail());
      responseObserver.onNext(
          DeleteUserResponse.newBuilder()
              .setSuccess(ok)
              .build()
      );
      responseObserver.onCompleted();
    } catch (NotFoundException ex) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage())
              .withCause(ex)
              .asRuntimeException()
      );
    }
  }

  @Override
  public void listUsers(
      final ListUsersRequest request,
      final StreamObserver<ListUsersResponse> responseObserver
  ) {
    try {
      // Authorization: only ADMIN or SUPER_ADMIN
      if (com.nuclei.user.util.JwtUtil.isAdminOrSuperAdmin(request.getAccessToken())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }
      final var pageResult = IUserService.listUsers(
          request.getPage(),
          request.getPageSize(),
          request.getRoleFilter() != UserRole.DUMMY_USER_ROLE ? request.getRoleFilter().name() : null,
          request.getAccessToken()
      );

      responseObserver.onNext(
          ListUsersResponse.newBuilder()
              .setTotal((int) pageResult.getTotalElements())
              .setPage(Math.max(request.getPage(), 1))
              .setPageSize(request.getPageSize() > 0 ? request.getPageSize() : Integer.MAX_VALUE)
              .addAllUsers(pageResult.getContent())
              .build()
      );
      responseObserver.onCompleted();

    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void addAddressToUser(
      final AddAddressToUserRequest request,
      final StreamObserver<AddAddressToUserResponse> responseObserver
  ) {
    try {
      final var result = IUserService.addAddressToUser(request.getEmail(), request.getAddress());
      responseObserver.onNext(AddAddressToUserResponse.newBuilder().setAddress(result).build());
      responseObserver.onCompleted();
    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void listAddressesByUser(
      final ListAddressesByUserRequest request,
      final StreamObserver<ListAddressesByUserResponse> responseObserver
  ) {
    try {
      final var list = IUserService.listAddressesByUser(request.getEmail());
      responseObserver.onNext(
          ListAddressesByUserResponse.newBuilder().addAllAddresses(list).build()
      );
      responseObserver.onCompleted();
    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void login(
      final LoginRequest request,
      final StreamObserver<LoginResponse> responseObserver
  ) {
    try {
      final LoginResponse response = IUserService.login(request);
      responseObserver.onNext(response);
      responseObserver.onCompleted();
    } catch (Exception ex) {
      responseObserver.onError(
          Status.UNAUTHENTICATED.withDescription("Invalid credentials" + ex.getMessage()).asRuntimeException()
      );
    }
  }
}
