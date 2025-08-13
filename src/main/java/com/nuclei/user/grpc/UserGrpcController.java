package com.nuclei.user.grpc;

import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.IUserService;
import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@GrpcService
@RequiredArgsConstructor
public class UserGrpcController extends UserServiceGrpc.UserServiceImplBase {

  private final IUserService IUserService;

  @Override
  public void createUser(
      final CreateUserRequest request,
      final StreamObserver<CreateUserResponse> responseObserver
  ) {
    try {
      final User protoUser = User.newBuilder()
          .setFullName(request.getFullName())
          .setEmail(request.getEmail())
          .setPhone(request.getPhone())
          .setGender(request.getGender())
          .setRole(request.getRole())
          .build();

      final User created = IUserService.createUser(protoUser);
      responseObserver.onNext(CreateUserResponse.newBuilder().setUser(created).build());
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      responseObserver.onError(
          Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void getUserById(
      final GetUserByIdRequest request,
      final StreamObserver<GetUserByIdResponse> responseObserver
  ) {
    try {
      final User user = IUserService.getUserById(request.getId());
      responseObserver.onNext(GetUserByIdResponse.newBuilder().setUser(user).build());
      responseObserver.onCompleted();
    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException()
      );
    }
  }

  @Override
  public void updateUser(
      final UpdateUserRequest request,
      final StreamObserver<UpdateUserResponse> responseObserver
  ) {
    try {
      // Fetch existing user from DB
      final User existingUser = IUserService.getUserById(request.getId());

      // Start building from existing values
      final User.Builder builder = existingUser.toBuilder();

      // Only update if the field is provided in request
      if (request.hasFullName()) {
        builder.setFullName(request.getFullName());
      }
      if (request.hasEmail()) {
        builder.setEmail(request.getEmail());
      }
      if (request.hasPhone()) {
        builder.setPhone(request.getPhone());
      }
      if (request.hasGender()) {
        builder.setGender(request.getGender());
      }
      if (request.hasRole()) {
        builder.setRole(request.getRole());
      }

      // Build the merged user proto
      final User updatedProto = builder.build();

      // Save changes
      final User updated = IUserService.updateUser(request.getId(), updatedProto);

      responseObserver.onNext(UpdateUserResponse.newBuilder().setUser(updated).build());
      responseObserver.onCompleted();

    } catch (NotFoundException nfe) {
      responseObserver.onError(
          Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException()
      );
    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException()
      );
    }
  }


  @Override
  public void deleteUser(
      final DeleteUserRequest request,
      final StreamObserver<DeleteUserResponse> responseObserver
  ) {
    try {
      final boolean ok = IUserService.deleteUser(request.getId());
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
          Status.INTERNAL.withDescription("Internal error")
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
      final int page = request.getPage() > 0 ? request.getPage() : 1;
      final int pageSize = request.getPageSize() > 0 ? request.getPageSize() : Integer.MAX_VALUE;

      final Pageable pageable = PageRequest.of(page - 1, pageSize);

      String roleFilter = null;
      if (request.getRoleFilter() != UserRole.DUMMY_USER_ROLE) {
        roleFilter = request.getRoleFilter().name();
      }

      final var pageResult = IUserService.listUsers(roleFilter, pageable);

      final ListUsersResponse.Builder resp = ListUsersResponse.newBuilder()
          .setTotal((int) pageResult.getTotalElements())
          .setPage(page)
          .setPageSize(pageSize);

      pageResult.getContent().forEach(resp::addUsers);

      responseObserver.onNext(resp.build());
      responseObserver.onCompleted();

    } catch (Exception ex) {
      responseObserver.onError(
          Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException()
      );
    }
  }
}
