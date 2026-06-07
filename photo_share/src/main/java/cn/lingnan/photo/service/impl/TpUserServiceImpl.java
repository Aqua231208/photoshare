package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpAlbum;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpUserMapper;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.JwtUtil;
import cn.lingnan.photo.util.MD5Util;
import cn.lingnan.photo.util.MinIOUtil;
import cn.lingnan.photo.util.ResultCodeEnum;
import lombok.extern.slf4j.Slf4j;
import cn.lingnan.photo.vo.LoginRequest;
import cn.lingnan.photo.vo.LoginResponse;
import cn.lingnan.photo.vo.RegisterRequest;
import cn.lingnan.photo.vo.RegisterResponse;
import cn.lingnan.photo.vo.AdminUserVO;
import cn.lingnan.photo.vo.UpdateUserRequest;
import cn.lingnan.photo.vo.UserInfoVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.regex.Pattern;

/**
* @author 86183
* @description 针对表【tp_user(用户表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Slf4j
@Service
public class TpUserServiceImpl extends ServiceImpl<TpUserMapper, TpUser>
    implements TpUserService{

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TpAlbumService albumService;

    @Autowired
    private MinIOUtil minIOUtil;

    @Autowired
    private cn.lingnan.photo.config.MinIOConfig minIOConfig;

    // 用户名正则：2-20位，可包含中文、字母、数字、下划线  ^[\u4e00-\u9fa5a-zA-Z_][\u4e00-\u9fa5a-zA-Z0-9_]{1,19}$
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[\\u4e00-\\u9fa5a-zA-Z_][\\u4e00-\\u9fa5a-zA-Z0-9_]{1,19}$");
    // 密码正则：8-20位，含大小写字母+数字
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[a-zA-Z\\d]{8,20}$");
    // 手机号正则：11位数字
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    // 邮箱正则
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterResponse register(RegisterRequest request) {
        // 1. 参数验证
        validateRegisterRequest(request);

        // 2. 检查用户名是否已存在
        if (getByUsername(request.getUsername()) != null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名已存在");
        }

        // 3. 检查手机号是否已存在
        if (getByPhone(request.getPhone()) != null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "手机号已被注册");
        }

        // 4. 如果提供了邮箱，检查邮箱是否已存在
        if (request.getEmail() != null && !request.getEmail().isEmpty()) {
            LambdaQueryWrapper<TpUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TpUser::getEmail, request.getEmail());
            wrapper.eq(TpUser::getIsDeleted, 0);
            if (this.getOne(wrapper) != null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "邮箱已被注册");
            }
        }

        // 5. 创建用户
        TpUser user = new TpUser();
        user.setUsername(request.getUsername());
        user.setPassword(MD5Util.encrypt(request.getPassword())); // 密码加密
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setStatus(1); // 正常状态
        user.setRole(0); // 默认普通用户
        user.setIsCertified(0); // 未认证
        user.setIsDeleted(0); // 未删除
        user.setCreateTime(new Date());
        user.setUpdateTime(new Date());
        this.save(user);

        // 6. 自动创建默认相册
        TpAlbum defaultAlbum = new TpAlbum();
        defaultAlbum.setUserId(user.getId());
        defaultAlbum.setName("默认相册");
        defaultAlbum.setDesc("默认相册");
        defaultAlbum.setPrivacy(0); // 仅自己可见
        defaultAlbum.setPicCount(0);
        defaultAlbum.setIsDeleted(0);
        defaultAlbum.setCreateTime(new Date());
        defaultAlbum.setUpdateTime(new Date());
        albumService.save(defaultAlbum);

        // 7. 生成Token（包含角色信息）
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        // 8. 构建响应
        RegisterResponse response = new RegisterResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setToken(token);

        return response;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 1. 参数验证
        if (request.getLoginType() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "登录类型不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "密码不能为空");
        }

        TpUser user = null;

        // 2. 根据登录类型查询用户
        if (request.getLoginType() == 1) {
            // 手机号+密码登录
            if (request.getPhone() == null || request.getPhone().trim().isEmpty()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "手机号不能为空");
            }
            user = getByPhone(request.getPhone());
            if (user == null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "手机号或密码错误");
            }
        } else if (request.getLoginType() == 2) {
            // 用户名+密码登录
            if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名不能为空");
            }
            user = getByUsername(request.getUsername());
            if (user == null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名或密码错误");
            }
        } else {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "登录类型错误（1=手机号+密码，2=用户名+密码）");
        }

        // 3. 验证密码
        if (!MD5Util.verify(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名或密码错误");
        }

        // 4. 检查账号状态
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "账号已被禁用");
        }

        // 5. 生成Token（包含角色信息）
        Integer role = user.getRole() != null ? user.getRole() : 0; // 默认为普通用户
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), role);

        // 6. 构建响应
        LoginResponse response = new LoginResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setAvatar(user.getAvatar());
        response.setRole(role);
        response.setToken(token);

        return response;
    }

    @Override
    public TpUser getByUsername(String username) {
        LambdaQueryWrapper<TpUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpUser::getUsername, username);
        wrapper.eq(TpUser::getIsDeleted, 0);
        return this.getOne(wrapper);
    }

    @Override
    public TpUser getByPhone(String phone) {
        LambdaQueryWrapper<TpUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpUser::getPhone, phone);
        wrapper.eq(TpUser::getIsDeleted, 0);
        return this.getOne(wrapper);
    }

    /**
     * 验证注册请求参数
     */
    private void validateRegisterRequest(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名不能为空");
        }
        if (!USERNAME_PATTERN.matcher(request.getUsername()).matches()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名格式不正确（2-20位，可包含中文、字母、数字、下划线）");
        }

        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "密码不能为空");
        }
        if (!PASSWORD_PATTERN.matcher(request.getPassword()).matches()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "密码格式不正确（8-20位，含大小写字母+数字）");
        }

        if (request.getPhone() == null || request.getPhone().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "手机号不能为空");
        }
        if (!PHONE_PATTERN.matcher(request.getPhone()).matches()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "手机号格式不正确（11位有效手机号）");
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (!EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "邮箱格式不正确");
            }
        }
    }

    @Override
    @Cacheable(cacheNames = "userInfo", key = "#userId")
    public UserInfoVO getUserInfo(Integer userId) {
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        UserInfoVO vo = new UserInfoVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setAvatar(user.getAvatar());
        // 手机号脱敏显示
        if (user.getPhone() != null && user.getPhone().length() == 11) {
            vo.setPhone(user.getPhone().substring(0, 3) + "****" + user.getPhone().substring(7));
        } else {
            vo.setPhone(user.getPhone());
        }
        vo.setEmail(user.getEmail());
        vo.setRealName(user.getRealName());
        vo.setIsCertified(user.getIsCertified() != null ? user.getIsCertified() : 0);
        vo.setRole(user.getRole() != null ? user.getRole() : 0);
        vo.setUserDesc(user.getUserDesc());
        // 格式化时间
        if (user.getCreateTime() != null) {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            vo.setCreateTime(sdf.format(user.getCreateTime()));
        }

        return vo;
    }

    @Override
    @CacheEvict(cacheNames = "userInfo", key = "#userId")
    public void updateUserInfo(Integer userId, UpdateUserRequest request) {
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        boolean needUpdate = false;

        // 更新用户名
        if (request.getUsername() != null && !request.getUsername().trim().isEmpty()) {
            if (!USERNAME_PATTERN.matcher(request.getUsername()).matches()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名格式不正确（2-20位，可包含中文、字母、数字、下划线）");
            }
            // 检查用户名是否已被其他用户使用
            TpUser existUser = getByUsername(request.getUsername());
            if (existUser != null && !existUser.getId().equals(userId)) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "用户名已被使用");
            }
            user.setUsername(request.getUsername());
            needUpdate = true;
        }

        // 更新头像
        if (request.getAvatar() != null && !request.getAvatar().trim().isEmpty()) {
            String oldAvatar = user.getAvatar();
            String newAvatar = request.getAvatar().trim();
            
            // 如果新头像和旧头像相同，不需要更新
            if (!newAvatar.equals(oldAvatar)) {
                user.setAvatar(newAvatar);
                needUpdate = true;
                
                // 如果旧头像是MinIO存储的，删除旧头像文件
                if (oldAvatar != null && !oldAvatar.trim().isEmpty()) {
                    // 判断是否是MinIO存储的头像
                    boolean isMinIOAvatar = false;
                    if (oldAvatar.contains("avatar/")) {
                        isMinIOAvatar = true;
                    } else if (minIOConfig != null && minIOConfig.getEndpoint() != null) {
                        String endpoint = minIOConfig.getEndpoint();
                        if (oldAvatar.contains(endpoint)) {
                            isMinIOAvatar = true;
                        }
                    }
                    
                    if (isMinIOAvatar) {
                        try {
                            minIOUtil.deleteFileByUrl(oldAvatar);
                            log.info("删除旧头像成功: userId={}, oldAvatar={}", userId, oldAvatar);
                        } catch (Exception e) {
                            // 删除失败不影响更新，只记录日志
                            log.warn("删除旧头像失败: userId={}, oldAvatar={}", userId, oldAvatar, e);
                        }
                    }
                }
            }
        }

        // 更新用户简介
        if (request.getUserDesc() != null) {
            user.setUserDesc(request.getUserDesc());
            needUpdate = true;
        }

        // 更新邮箱
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (!EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "邮箱格式不正确");
            }
            // 检查邮箱是否已被其他用户使用
            LambdaQueryWrapper<TpUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TpUser::getEmail, request.getEmail());
            wrapper.eq(TpUser::getIsDeleted, 0);
            wrapper.ne(TpUser::getId, userId);
            if (this.getOne(wrapper) != null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "邮箱已被使用");
            }
            user.setEmail(request.getEmail());
            needUpdate = true;
        }

        if (needUpdate) {
            user.setUpdateTime(new Date());
            this.updateById(user);
        }
    }

    @Override
    public void certify(Integer userId, String realName, String idCard, String idCardFront, String idCardBack) {
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        // 参数验证
        if (realName == null || realName.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "真实姓名不能为空");
        }
        if (idCard == null || idCard.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "身份证号不能为空");
        }
        if (idCardFront == null || idCardFront.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "身份证正面照不能为空");
        }
        if (idCardBack == null || idCardBack.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "身份证背面照不能为空");
        }

        // 身份证号加密存储（这里简单处理，实际应该使用更安全的加密方式）
        user.setRealName(realName);
        user.setIdCard(MD5Util.encrypt(idCard)); // 身份证号加密存储
        user.setIsCertified(0); // 提交后状态为待审核
        user.setUpdateTime(new Date());
        this.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "userInfo", key = "#userId")
    public void updateAvatar(Integer userId, String avatarUrl) {
        if (avatarUrl == null || avatarUrl.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "头像URL不能为空");
        }
        
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        // 保存旧头像URL用于后续删除
        String oldAvatar = user.getAvatar();

        // 先更新数据库
        user.setAvatar(avatarUrl);
        user.setUpdateTime(new Date());
        boolean updateSuccess = this.updateById(user);
        
        if (!updateSuccess) {
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "更新头像失败");
        }

        // 数据库更新成功后再删除旧头像文件（异步删除，避免影响主流程）
        if (oldAvatar != null && !oldAvatar.trim().isEmpty() && !oldAvatar.equals(avatarUrl)) {
            // 判断是否是MinIO存储的头像（通过URL特征判断）
            boolean isMinIOAvatar = false;
            if (oldAvatar.contains("avatar/")) {
                isMinIOAvatar = true;
            } else if (minIOConfig != null && minIOConfig.getEndpoint() != null) {
                // 检查是否包含MinIO的endpoint
                String endpoint = minIOConfig.getEndpoint();
                if (oldAvatar.contains(endpoint)) {
                    isMinIOAvatar = true;
                }
            }
            
            if (isMinIOAvatar) {
                try {
                    minIOUtil.deleteFileByUrl(oldAvatar);
                    log.info("删除旧头像成功: userId={}, oldAvatar={}", userId, oldAvatar);
                } catch (Exception e) {
                    // 删除失败不影响更新，只记录日志
                    log.warn("删除旧头像失败: userId={}, oldAvatar={}", userId, oldAvatar, e);
                }
            }
        }
    }

    @Override
    public IPage<AdminUserVO> getUserList(String username, String phone, Integer status, Integer role,
                                          Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpUser::getIsDeleted, 0);

        // 用户名模糊搜索
        if (username != null && !username.trim().isEmpty()) {
            wrapper.like(TpUser::getUsername, username);
        }

        // 手机号模糊搜索
        if (phone != null && !phone.trim().isEmpty()) {
            wrapper.like(TpUser::getPhone, phone);
        }

        // 账号状态筛选
        if (status != null) {
            wrapper.eq(TpUser::getStatus, status);
        }

        // 用户角色筛选
        if (role != null) {
            wrapper.eq(TpUser::getRole, role);
        }

        wrapper.orderByDesc(TpUser::getCreateTime);

        // 分页查询
        Page<TpUser> page = new Page<>(pageNum, pageSize);
        IPage<TpUser> userPage = this.page(page, wrapper);

        // 转换为VO
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return userPage.convert(user -> {
            AdminUserVO vo = new AdminUserVO();
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
            vo.setPhone(user.getPhone());
            vo.setEmail(user.getEmail());
            vo.setRealName(user.getRealName());
            vo.setIsCertified(user.getIsCertified());
            vo.setStatus(user.getStatus());
            vo.setRole(user.getRole());
            if (user.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(user.getCreateTime()));
            }
            if (user.getUpdateTime() != null) {
                vo.setUpdateTime(sdf.format(user.getUpdateTime()));
            }
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Integer adminId, Integer userId, Integer status) {
        // 1. 验证管理员权限
        TpUser admin = this.getById(adminId);
        if (admin == null || admin.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "管理员不存在");
        }
        if (admin.getRole() == null || admin.getRole() != 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作");
        }

        // 2. 验证目标用户
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        // 3. 不能禁用管理员账号
        if (user.getRole() != null && user.getRole() == 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "不能禁用管理员账号");
        }

        // 4. 不能修改自己的账号状态
        if (userId.equals(adminId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "不能修改自己的账号状态");
        }

        // 5. 验证状态值
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "状态值错误（0=禁用，1=正常）");
        }

        // 6. 更新状态
        user.setStatus(status);
        user.setUpdateTime(new Date());
        this.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Integer adminId, Integer userId) {
        // 1. 验证管理员权限
        TpUser admin = this.getById(adminId);
        if (admin == null || admin.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "管理员不存在");
        }
        if (admin.getRole() == null || admin.getRole() != 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作");
        }

        // 2. 验证目标用户
        TpUser user = this.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "用户不存在");
        }

        // 3. 不能删除管理员账号
        if (user.getRole() != null && user.getRole() == 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "不能删除管理员账号");
        }

        // 4. 不能删除自己的账号
        if (userId.equals(adminId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "不能删除自己的账号");
        }

        // 5. 逻辑删除
        user.setIsDeleted(1);
        user.setUpdateTime(new Date());
        this.updateById(user);
    }
}




