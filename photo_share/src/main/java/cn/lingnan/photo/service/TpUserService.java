package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.vo.LoginRequest;
import cn.lingnan.photo.vo.LoginResponse;
import cn.lingnan.photo.vo.RegisterRequest;
import cn.lingnan.photo.vo.RegisterResponse;
import cn.lingnan.photo.vo.UpdateUserRequest;
import cn.lingnan.photo.vo.UserInfoVO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_user(用户表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpUserService extends IService<TpUser> {

    /**
     * 用户注册
     */
    RegisterResponse register(RegisterRequest request);

    /**
     * 用户登录
     */
    LoginResponse login(LoginRequest request);

    /**
     * 根据用户名查询用户
     */
    TpUser getByUsername(String username);

    /**
     * 根据手机号查询用户
     */
    TpUser getByPhone(String phone);

    /**
     * 根据用户ID获取用户信息
     */
    UserInfoVO getUserInfo(Integer userId);

    /**
     * 更新用户信息
     */
    void updateUserInfo(Integer userId, UpdateUserRequest request);

    /**
     * 实名认证
     */
    void certify(Integer userId, String realName, String idCard, String idCardFront, String idCardBack);

    /**
     * 更新用户头像
     */
    void updateAvatar(Integer userId, String avatarUrl);

    /**
     * 获取用户列表（管理员）
     */
    com.baomidou.mybatisplus.core.metadata.IPage<cn.lingnan.photo.vo.AdminUserVO> getUserList(
            String username, String phone, Integer status, Integer role,
            Integer pageNum, Integer pageSize);

    /**
     * 修改用户状态（管理员）
     */
    void updateUserStatus(Integer adminId, Integer userId, Integer status);

    /**
     * 删除用户（管理员）
     */
    void deleteUser(Integer adminId, Integer userId);
}
