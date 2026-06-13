package com.yupi.cnbluepicture.infrastructure.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.domain.user.repository.UserRepository;
import com.yupi.cnbluepicture.infrastructure.mapper.UserMapper;
import org.springframework.stereotype.Service;

/**
 * 用户仓储实现
 */
@Service
public class UserRepositoryImpl extends ServiceImpl<UserMapper, User> implements UserRepository {

}
