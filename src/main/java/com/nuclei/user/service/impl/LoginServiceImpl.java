package com.nuclei.user.service.impl;

import com.nuclei.user.dao.IUserDao;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.exception.NotFoundException;
import com.nuclei.user.service.ICacheService;
import com.nuclei.user.service.ILoginService;
import com.nuclei.user.util.SecurityUtils;
import com.nuclei.user.validation.LoginRequestValidator;
import com.nuclei.user.v1.messages.LoginRequest;
import com.nuclei.user.v1.messages.LoginResponse;


import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class LoginServiceImpl implements ILoginService {

  private final IUserDao userDao;
  private final ICacheService cacheService;

  public LoginServiceImpl(IUserDao userDao, ICacheService cacheService) {
    this.userDao = userDao;
    this.cacheService = cacheService;
  }

  @Override
  @Transactional(readOnly = true)
  public LoginResponse login(final LoginRequest request) {
    LoginRequestValidator.validate(request);
    
    final UserEntity user = userDao.findByEmailHashAndStatusTrue(SecurityUtils.sha256Hex(request.getEmail()))
        .orElseThrow(() -> new NotFoundException("User not found or has been deleted"));
    
    if (!SecurityUtils.verifyPassword(request.getPassword(), user.getPasswordHash())) {
      throw new NotFoundException("Invalid credentials");
    }

    cacheService.cacheUser(user.getUserId(), user);
    
    final String token = SecurityUtils.generateJwtToken(user.getEmail(), user.getRole(), user.getUserId());
    return LoginResponse.newBuilder()
        .setAccessToken(token)
        .setUserId(user.getUserId())
        .build();
  }
}
