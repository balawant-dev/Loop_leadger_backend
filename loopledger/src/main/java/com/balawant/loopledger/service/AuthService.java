package com.balawant.loopledger.service;

import com.balawant.loopledger.dto.request.LoginRequest;
import com.balawant.loopledger.dto.request.RegisterRequest;
import com.balawant.loopledger.dto.response.AuthResponse;
import com.balawant.loopledger.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getCurrentUser(String email);
}
