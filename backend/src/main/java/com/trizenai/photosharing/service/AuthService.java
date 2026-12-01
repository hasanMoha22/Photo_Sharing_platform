package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.auth.AuthResponse;
import com.trizenai.photosharing.dto.auth.LoginRequest;
import com.trizenai.photosharing.dto.auth.RegisterRequest;
import com.trizenai.photosharing.dto.auth.UserDto;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.exception.ConflictException;
import com.trizenai.photosharing.exception.UnauthorizedException;
import com.trizenai.photosharing.mapper.UserMapper;
import com.trizenai.photosharing.repository.UserRepository;
import com.trizenai.photosharing.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = User.builder()
                .name(request.name())
                .email(request.email().toLowerCase())
                .password(passwordEncoder.encode(request.password())) // BCrypt hash, never plain text
                .role(request.role())
                .build();
        user = userRepository.save(user);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, UserMapper.toDto(user));
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        } catch (BadCredentialsException e) {
            throw new UnauthorizedException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, UserMapper.toDto(user));
    }

    public UserDto getCurrentUser(User user) {
        return UserMapper.toDto(user);
    }
}
