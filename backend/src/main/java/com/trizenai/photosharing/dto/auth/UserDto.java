package com.trizenai.photosharing.dto.auth;

import com.trizenai.photosharing.entity.Role;

public record UserDto(Long id, String name, String email, Role role) {}
