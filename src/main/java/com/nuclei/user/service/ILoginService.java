package com.nuclei.user.service;

import com.nuclei.user.v1.messages.LoginRequest;
import com.nuclei.user.v1.messages.LoginResponse;

public interface ILoginService {

  LoginResponse login(LoginRequest request);
}
