package org.example.feign.config;

import feign.Logger;
import org.example.feign.clients.fallback.UserClientFallbackFactory;
import org.springframework.context.annotation.Bean;

public class DefaultFeignConfiguration {
  @Bean
  public Logger.Level logLevel() {
    // 包含四种不同的级别: NONE, BASIC, HEADERS, FULL
    return Logger.Level.BASIC;
  }

  @Bean
  public UserClientFallbackFactory userClientFallbackFactory() {
    return new UserClientFallbackFactory();
  }
}
