package com.yupi.yupicturebackend.model.vo;

import com.yupi.cnbluepicture.interfaces.vo.space.SpaceVO;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpaceVOTest {

    @Test
    void privateSpaceDefaultsMatchFrontendContract() {
        Space space = new Space();
        space.setSpaceName("test-space");

        SpaceVO spaceVO = SpaceVO.objToVo(space);

        assertEquals(0, spaceVO.getSpaceType());
        assertTrue(spaceVO.getPermissionList().isEmpty());
    }
}
