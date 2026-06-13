package com.yupi.cnbluepicture.infrastructure.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import com.yupi.cnbluepicture.domain.space.repository.SpaceRepository;
import com.yupi.cnbluepicture.infrastructure.mapper.SpaceMapper;
import org.springframework.stereotype.Service;

@Service
public class SpaceRepositoryImpl extends ServiceImpl<SpaceMapper, Space> implements SpaceRepository {
}
