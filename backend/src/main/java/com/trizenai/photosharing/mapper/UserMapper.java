package com.trizenai.photosharing.mapper;

import com.trizenai.photosharing.dto.auth.UserDto;
import com.trizenai.photosharing.entity.User;

public class UserMapper {
    private UserMapper() {}

    public static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
