package org.example.feign.clients;

import org.example.feign.clients.fallback.UserClientFallbackFactory;
import org.example.feign.pojo.User;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// @FeignClient 注解中的 value 属性指定了要调用的服务名称
@FeignClient(value = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {
  @GetMapping("/user/{id}")
  User findById(@PathVariable Long id);
}
