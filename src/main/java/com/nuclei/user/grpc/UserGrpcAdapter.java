package com.nuclei.user.grpc;

import com.nuclei.user.service.port.UserPort;
import com.nuclei.user.v1.messages.*;
import com.nuclei.user.v1.services.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@GrpcService
@RequiredArgsConstructor
public class UserGrpcAdapter extends UserServiceGrpc.UserServiceImplBase {

  private final UserPort userPort;

  @Override
  public void createUser(CreateUserRequest request, StreamObserver<CreateUserResponse> responseObserver) {
    try {
      User protoUser = User.newBuilder()
          .setFullName(request.getFullName())
          .setEmail(request.getEmail())
          .setPhone(request.getPhone())
          .setGender(request.getGender())
          .setRole(request.getRole())
          .build();

      User created = userPort.createUser(protoUser);
      responseObserver.onNext(CreateUserResponse.newBuilder().setUser(created).build());
      responseObserver.onCompleted();
    } catch (IllegalArgumentException ex) {
      responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
    } catch (Exception ex) {
      responseObserver.onError(Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException());
    }
  }

  @Override
  public void getUserById(GetUserByIdRequest request, StreamObserver<GetUserByIdResponse> responseObserver) {
    try {
      User user = userPort.getUserById(request.getId());
      responseObserver.onNext(GetUserByIdResponse.newBuilder().setUser(user).build());
      responseObserver.onCompleted();
    } catch (com.nuclei.user.exception.NotFoundException nfe) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException());
    } catch (Exception ex) {
      responseObserver.onError(Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException());
    }
  }

  @Override
  public void updateUser(UpdateUserRequest request, StreamObserver<UpdateUserResponse> responseObserver) {
    try {
      User proto = User.newBuilder()
          .setFullName(request.getFullName())
          .setEmail(request.getEmail())
          .setPhone(request.getPhone())
          .setGender(request.getGender())
          .setRole(request.getRole())
          .build();

      User updated = userPort.updateUser(request.getId(), proto);
      responseObserver.onNext(UpdateUserResponse.newBuilder().setUser(updated).build());
      responseObserver.onCompleted();
    } catch (com.nuclei.user.exception.NotFoundException nfe) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(nfe.getMessage()).asRuntimeException());
    } catch (Exception ex) {
      responseObserver.onError(Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException());
    }
  }

  @Override
  public void deleteUser(DeleteUserRequest request, StreamObserver<DeleteUserResponse> responseObserver) {
    try {
      boolean ok = userPort.deleteUser(request.getId());
      responseObserver.onNext(DeleteUserResponse.newBuilder().setSuccess(ok).build());
      responseObserver.onCompleted();
    } catch (Exception ex) {
      responseObserver.onError(Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException());
    }
  }

  @Override
  public void listUsers(ListUsersRequest request, StreamObserver<ListUsersResponse> responseObserver) {
    try {
      int page = Math.max(1, request.getPage());
      int pageSize = Math.max(1, request.getPageSize());
      Pageable pageable = PageRequest.of(page - 1, pageSize);

      var pageResult = userPort.listUsers(request.getRoleFilter().name(), pageable);
      ListUsersResponse.Builder resp = ListUsersResponse.newBuilder()
          .setTotal((int) pageResult.getTotalElements())
          .setPage(page)
          .setPageSize(pageSize);

      pageResult.getContent().forEach(u -> resp.addUsers(u));
      responseObserver.onNext(resp.build());
      responseObserver.onCompleted();
    } catch (Exception ex) {
      responseObserver.onError(Status.INTERNAL.withDescription("Internal error").withCause(ex).asRuntimeException());
    }
  }
}
