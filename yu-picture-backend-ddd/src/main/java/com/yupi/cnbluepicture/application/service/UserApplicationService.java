package com.yupi.cnbluepicture.application.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.infrastructure.common.DeleteRequest;
import com.yupi.cnbluepicture.interfaces.dto.user.UserLoginRequest;
import com.yupi.cnbluepicture.interfaces.dto.user.UserQueryRequest;
import com.yupi.cnbluepicture.interfaces.dto.user.UserRegisterRequest;
import com.yupi.cnbluepicture.interfaces.vo.user.LoginUserVO;
import com.yupi.cnbluepicture.interfaces.vo.user.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Set;

/**
 * @author LENOVO
 * @description 针对表【user(用户)】的数据库操作Service
 * @createDate 2026-05-23 15:33:08
 */
public interface UserApplicationService  {

    /**
     * 用户注册
     *
     * @param userRegisterRequest
     * @return
     */
    long userRegister(UserRegisterRequest userRegisterRequest);

    String getEncryPassword(String userPassword);

    /**
     * 用户登录
     *
     * @param userLoginRequest

     * @return 脱敏后的用户信息
     */
    LoginUserVO userLogin(UserLoginRequest userLoginRequest , HttpServletRequest request);


    /**
     * 获取登录后的用户信息
     *
     * @param user
     * @return
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 获取当前登录用户
     */

    User getLoginUser(HttpServletRequest request);

    /**
     * 注销用户
     */
    boolean userLogout(HttpServletRequest request);

    /**
     * 获取脱敏后的用户信息
     */
    UserVO getUserVO(User user);

    /**
     * 获取脱敏后的用户信息列表
     */
    List<UserVO> getUserVoList(List<User> userList);


    /**
     * 获取查询条件
     */
    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);



    long addUser(User user);

    User getUserById(long id);

    UserVO getUserVOById(long id);

    boolean deleteUser(DeleteRequest deleteRequest);

    void updateUser(User user);

    Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest);

    List<User> listByIds(Set<Long> userIdSet);

    String getEncryptPassword(String userPassword);

    Long saveUser(User userEntity);
}
