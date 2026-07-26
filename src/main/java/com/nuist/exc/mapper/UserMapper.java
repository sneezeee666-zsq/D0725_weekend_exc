package com.nuist.exc.mapper;


import com.nuist.exc.entity.User;
import com.nuist.exc.vo.Result;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper {
    User getUserById(Long id);
    //查询所有用户
    List<User> selectAll();

    Integer addUser(User user);

    //返回更新的行数
    Integer updateUser(@Param("id")Long id, @Param("user")User user);

    void deleteUser(Long id);

    User getUserByIdWithProfile(Long id);

    User getUserByIdWithOrders(Long id);

    User selectByName(String name);
}
