package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;

import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import com.nuclei.user.util.JwtUtil;

@Slf4j
@GrpcService
public class UserGrpcController extends UserServiceGrpc.UserServiceImplBase {

  private final IUserService IUserService;

  public UserGrpcController(
      final IUserService IUserService
  ) {

    this.IUserService = IUserService;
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

      final User user = IUserService.getUserById(request.getUserId());
      log.info("getUserById: {}", user);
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
      // Get auth context from interceptor
      final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
      if (auth == null) {
        responseObserver.onError(Status.UNAUTHENTICATED.withDescription("Missing/invalid token").asRuntimeException());
        return;
      }

      // Authorization: only same user or admin/super_admin
      final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
      if (!allowed && !request.getUserId().equals(auth.getUserId())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }

      final User updated = IUserService.updateUser(request);

      responseObserver.onNext(UpdateUserResponse.newBuilder().setUser(updated).build());
      responseObserver.onCompleted();

    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).asRuntimeException()
      );
    }
  }


  @Override
  public void deleteUser(
      final DeleteUserRequest request,
      final StreamObserver<DeleteUserResponse> responseObserver
  ) {
    try {
      // Get auth context from interceptor
      final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
      if (auth == null) {
        responseObserver.onError(Status.UNAUTHENTICATED.withDescription("Missing/invalid token").asRuntimeException());
        return;
      }

      // Authorization: only same user or admin/super_admin
      final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
      if (!allowed && !request.getUserId().equals(auth.getUserId())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }

      final boolean ok = IUserService.deleteUser(request.getUserId());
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
      // Get auth context from interceptor
      final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
      if (auth == null) {
        responseObserver.onError(Status.UNAUTHENTICATED.withDescription("Missing/invalid token").asRuntimeException());
        return;
      }

      // Authorization: only ADMIN or SUPER_ADMIN
      if (!JwtUtil.isAdminOrSuperAdminRole(auth.getRole())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }

      final var pageResult = IUserService.listUsers(
          request.getPage(),
          request.getPageSize(),
          request.getRoleFilter() != UserRole.DUMMY_USER_ROLE ? request.getRoleFilter().name() : null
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
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void addAddressToUser(
      final AddAddressToUserRequest request,
      final StreamObserver<AddAddressToUserResponse> responseObserver
  ) {
    try {
      // Get auth context from interceptor
      final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
      if (auth == null) {
        responseObserver.onError(Status.UNAUTHENTICATED.withDescription("Missing/invalid token").asRuntimeException());
        return;
      }

      // Authorization: only same user or admin/super_admin
      final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
      if (!allowed && !request.getUserId().equals(auth.getUserId())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }

      final var result = IUserService.addAddressToUser(request.getUserId(), request.getAddress());
      responseObserver.onNext(AddAddressToUserResponse.newBuilder().setAddress(result).build());
      responseObserver.onCompleted();
    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).asRuntimeException()
      );
    }
  }

  @Override
  public void listAddressesByUser(
      final ListAddressesByUserRequest request,
      final StreamObserver<ListAddressesByUserResponse> responseObserver
  ) {
    try {
      // Get auth context from interceptor
      final AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
      if (auth == null) {
        responseObserver.onError(Status.UNAUTHENTICATED.withDescription("Missing/invalid token").asRuntimeException());
        return;
      }

      // Authorization: only same user or admin/super_admin
      final boolean allowed = "ADMIN".equals(auth.getRole()) || "SUPER_ADMIN".equals(auth.getRole());
      if (!allowed && !request.getUserId().equals(auth.getUserId())) {
        responseObserver.onError(Status.PERMISSION_DENIED.withDescription("Forbidden").asRuntimeException());
        return;
      }

      final var list = IUserService.listAddressesByUser(request.getUserId());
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
          Status.INTERNAL.withDescription("Internal error" + ex.getMessage()).asRuntimeException()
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
