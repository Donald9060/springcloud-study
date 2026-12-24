package org.example.user.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.user.pojo.User;

public interface UserMapper {
  @Select("select id, username, address from t_user where id = #{id}")
  User findById(@Param("id") Long id);
}
