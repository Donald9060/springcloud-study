package org.example.order.mapper;

import org.apache.ibatis.annotations.Select;
import org.example.order.pojo.Order;

public interface OrderMapper {
  @Select("select id, price, name, num, user_id from t_order where id = #{id}")
  Order findById(Long id);
}
