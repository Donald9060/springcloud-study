package org.example.feign.clients.fallback;

import lombok.extern.slf4j.Slf4j;
import org.example.feign.clients.UserClient;
import org.example.feign.pojo.User;
import org.springframework.cloud.openfeign.FallbackFactory;

@Slf4j
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {
  @Override
  public UserClient create(Throwable throwable) {
    // 创建 UserClient 接口实现类, 实现其中的方法, 编写失败降级的处理逻辑
    return new UserClient() {
      @Override
      public User findById(Long id) {
        // 记录异常信息
        log.error("查询用户异常", throwable);
        // 根据业务需求返回默认的数据, 这里是空用户
        return new User();
      }
    };
  }
}
