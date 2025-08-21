package com.nuclei.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import com.nuclei.user.grpc.AuthServerInterceptor;

@SpringBootApplication
public class UserServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(UserServiceApplication.class, args);
  }

  @GrpcGlobalServerInterceptor
  @Bean
  public AuthServerInterceptor authServerInterceptor() {
    return new AuthServerInterceptor();
  }
}
