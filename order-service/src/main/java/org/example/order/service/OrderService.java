package org.example.order.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import lombok.extern.slf4j.Slf4j;
import org.example.feign.clients.UserClient;
import org.example.feign.pojo.User;
import org.example.order.mapper.OrderMapper;
import org.example.order.pojo.Order;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class OrderService {
  private final OrderMapper orderMapper;
  private final UserClient userClient;

  public OrderService(OrderMapper orderMapper, UserClient userClient) {
    this.orderMapper = orderMapper;
    this.userClient = userClient;
  }

  public Order queryOrderById(Long orderId) {
    // 查询订单
    Order order = orderMapper.findById(orderId);

    // 订单不存在时直接返回, 避免 userId 空指针
    if (order == null) {
      log.debug("订单不存在, orderId={}", orderId);
      return null;
    }

    // 使用 Feign 调用用户服务
    // 查询用户
    User user = userClient.findById(order.getUserId());
    order.setUser(user);

    return order;
  }

  // 添加 Sentinel 资源
  @SentinelResource("goods")
  public void queryGoods() {
    log.info("查询商品");
  }
}
