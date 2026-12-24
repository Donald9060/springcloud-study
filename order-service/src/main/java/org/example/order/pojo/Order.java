package org.example.order.pojo;

import lombok.Data;
import org.example.feign.pojo.User;

import java.math.BigDecimal;

@Data
public class Order {
  private Long id;
  private BigDecimal price;
  private String name;
  private Integer num;
  private Long userId;
  private User user;
}
