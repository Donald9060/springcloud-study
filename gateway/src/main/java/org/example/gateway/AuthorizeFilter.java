package org.example.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

// 全局过滤器, order 一样, defaultFilter -> 路由过滤器 -> GlobalFilter
// @Order(-1) // 设置过滤器的执行优先级, 可以通过实现 Ordered 接口代替
@Component
public class AuthorizeFilter implements GlobalFilter, Ordered {
  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    // GET http://localhost:10010/user/1?authorization=admin
    // 获取请求参数
    ServerHttpRequest request = exchange.getRequest();
    MultiValueMap<String, String> params = request.getQueryParams();
    // 获取 authorization 参数
    String auth = params.getFirst("authorization");
    // 校验
    if ("admin".equals(auth)) {
      // 放行
      return chain.filter(exchange);
    }
    // 禁止访问, 设置状态码并结束处理
    exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
    return exchange.getResponse().setComplete();
  }

  @Override
  public int getOrder() {
    return -1;
  }
}
