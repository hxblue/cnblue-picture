package com.yupi.cnbluepicture.infrastructure.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.cnbluepicture.domain.space.entity.SpaceUser;
import com.yupi.cnbluepicture.domain.space.repository.SpaceUserRepository;
import com.yupi.cnbluepicture.infrastructure.mapper.SpaceUserMapper;
import org.springframework.stereotype.Service;

@Service
public class SpaceUserRepositoryImpl extends ServiceImpl<SpaceUserMapper, SpaceUser> implements SpaceUserRepository {
}
