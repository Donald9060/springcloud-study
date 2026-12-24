package org.example.user.controller;

import org.example.user.config.UserProperties;
import org.example.user.pojo.User;
import org.example.user.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@RestController
@RefreshScope
public class UserController {
  private final UserService userService;
  private final UserProperties userProperties;

  // 注入 nacos 中的配置属性, 默认值兜底
  @Value("${pattern.dateformat:yyyy-MM-dd HH:mm:ss}")
  private String dateFormat;

  // 熔断演示开关: true 时 id=1 慢调用 60ms, id=2 抛异常
  @Value("${user.demo-circuit-breaker:false}")
  private boolean demoCircuitBreaker;

  public UserController(UserService userService, UserProperties userProperties) {
    this.userService = userService;
    this.userProperties = userProperties;
  }

  @GetMapping("/user")
  public String getUser() {
    return "username=" + userProperties.getUsername() + ", age=" + userProperties.getAge();
  }

  /**
   * GET /user/1
   *
   * @param id 用户 id
   * @return 用户
   */
  @GetMapping("/user/{id}")
  public User getUserById(@PathVariable Long id) {
    if (demoCircuitBreaker) {
      if (id == 1) {
        // id 为 1 时, 触发慢调用
        try {
          TimeUnit.MILLISECONDS.sleep(60);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      } else if (id == 2) {
        // id 为 2 时, 触发异常
        throw new RuntimeException("触发异常比例熔断");
      }
    }

    return userService.queryById(id);
  }

  @GetMapping("/user/now")
  public String getCurrentTime() {
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern(dateFormat));
  }
}
