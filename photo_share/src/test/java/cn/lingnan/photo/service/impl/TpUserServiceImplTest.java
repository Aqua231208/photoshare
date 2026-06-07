package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpUserMapper;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.util.JwtUtil;
import cn.lingnan.photo.util.MinIOUtil;
import cn.lingnan.photo.vo.LoginRequest;
import cn.lingnan.photo.vo.RegisterRequest;
import cn.lingnan.photo.vo.UserInfoVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("用户服务测试")
class TpUserServiceImplTest {

    @Mock
    private TpUserMapper userMapper;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private TpAlbumService albumService;
    @Mock
    private MinIOUtil minIOUtil;
    @Mock
    private cn.lingnan.photo.config.MinIOConfig minIOConfig;

    @InjectMocks
    private TpUserServiceImpl userService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "baseMapper", userMapper);
    }

    @Nested
    @DisplayName("注册")
    class RegisterTests {

        @Test
        @DisplayName("密码格式不正确时抛出异常")
        void shouldFailWhenPasswordInvalid() {
            RegisterRequest req = new RegisterRequest();
            req.setUsername("testUser");
            req.setPassword("123");
            req.setPhone("13800138000");

            BusinessException ex = assertThrows(BusinessException.class, () -> userService.register(req));
            assertTrue(ex.getMessage().contains("密码"));
        }

        @Test
        @DisplayName("手机号格式不正确时抛出异常")
        void shouldFailWhenPhoneInvalid() {
            RegisterRequest req = new RegisterRequest();
            req.setUsername("testUser");
            req.setPassword("Test1234");
            req.setPhone("12345");

            BusinessException ex = assertThrows(BusinessException.class, () -> userService.register(req));
            assertTrue(ex.getMessage().contains("手机号"));
        }
    }

    @Nested
    @DisplayName("登录")
    class LoginTests {

        @Test
        @DisplayName("登录类型参数错误时抛出异常")
        void shouldFailWhenLoginTypeInvalid() {
            LoginRequest req = new LoginRequest();
            req.setLoginType(99);
            req.setUsername("testUser");
            req.setPassword("Test1234");

            BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(req));
            assertTrue(ex.getMessage().contains("登录类型"));
        }

        @Test
        @DisplayName("用户名不存在时抛出异常")
        void shouldFailWhenUserNotFound() {
            LoginRequest req = new LoginRequest();
            req.setLoginType(2);
            req.setUsername("nonexistent");
            req.setPassword("Test1234");

            when(userMapper.selectOne(any())).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(req));
            assertTrue(ex.getMessage().contains("用户名或密码错误"));
        }
    }

    @Nested
    @DisplayName("用户信息")
    class UserInfoTests {

        @Test
        @DisplayName("手机号脱敏")
        void shouldMaskPhoneInUserInfo() {
            TpUser user = new TpUser();
            user.setId(1);
            user.setUsername("testUser");
            user.setPhone("13812345678");
            user.setIsCertified(1);
            user.setRole(0);
            user.setIsDeleted(0);

            when(userMapper.selectById(1)).thenReturn(user);

            UserInfoVO vo = userService.getUserInfo(1);

            assertEquals("138****5678", vo.getPhone());
        }
    }
}
