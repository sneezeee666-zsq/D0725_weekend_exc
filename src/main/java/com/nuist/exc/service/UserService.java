package com.nuist.exc.service;

import com.github.pagehelper.PageInfo;
import com.nuist.exc.entity.User;
import com.nuist.exc.vo.Result;

public interface UserService {
    Result<User> getUserById(Long id);
    PageInfo<User> selectAll(Integer pageNum, Integer pageSize);

    User addUser(User user);

    User updateUser(Long id, User user);

    Long deleteUser(Long id);

    User getUserByIdWithProfile(Long id);

    User getUserByIdWithOrders(Long id);

    Result<User> login(String username, String password);
}
