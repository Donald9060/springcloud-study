package org.example.order.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import lombok.extern.slf4j.Slf4j;
import org.example.order.pojo.Order;
import org.example.order.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("order")
public class OrderController {
  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
  }

  // 热点参数限流
  // 注意: 注解资源被限流时不会走 SentinelExceptionHandler, 必须配置 blockHandler, 否则返回 500
  @SentinelResource(value = "hot", blockHandler = "hotBlockHandler")
  // 流控模式 - 直接
  @GetMapping("{orderId}")
  public Order getOrderById(@PathVariable("orderId") Long orderId) {
    // 根据 id 查询订单并返回
    return orderService.queryOrderById(orderId);
  }

  // 限流降级方法: 必须与原方法同参数同返回值, 末尾多一个 BlockException 参数
  public Order hotBlockHandler(Long orderId, BlockException e) {
    log.warn("订单查询被 Sentinel 拦截, orderId={}, exceptionType={}", orderId, e.getClass().getSimpleName());
    return null;
  }

  // 流控模式 - 关联
  @GetMapping("/query")
  public String queryOrder() {
    // 查询商品
    orderService.queryGoods();
    return "查询订单成功";
  }

  @GetMapping("/update")
  public String updateOrder() {
    return "更新订单成功";
  }

  // 流控模式 - 链路
  @GetMapping("/save")
  public String saveOrder() {
    // 查询商品
    orderService.queryGoods();
    // 新增订单
    log.info("新增订单");
    return "新增订单成功";
  }
}
