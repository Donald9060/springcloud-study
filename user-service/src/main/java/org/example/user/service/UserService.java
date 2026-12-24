package org.example.user.service;

import org.example.user.mapper.UserMapper;
import org.example.user.pojo.User;
import org.springframework.stereotype.Service;

@Service
public class UserService {
  private final UserMapper userMapper;

  public UserService(UserMapper userMapper) {
    this.userMapper = userMapper;
  }

  public User queryById(Long id) {
    return userMapper.findById(id);
  }
}
