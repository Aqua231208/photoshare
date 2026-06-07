# 用户角色功能使用说明

## 一、数据库迁移

### 1. 执行SQL脚本
执行 `add_user_role_column.sql` 脚本，为 `tp_user` 表添加 `role` 字段：

```sql
ALTER TABLE tp_user 
ADD COLUMN `role` TINYINT NOT NULL DEFAULT 0 COMMENT '用户角色：0=普通用户，1=管理员' AFTER `status`;
```

### 2. 设置管理员
将指定用户设置为管理员（将 `{userId}` 替换为实际用户ID）：

```sql
UPDATE tp_user SET `role` = 1 WHERE id = {userId};
```

## 二、代码使用示例

### 1. 在Controller中使用权限检查

#### 方式一：使用AuthUtil工具类（推荐）

```java
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    
    @Autowired
    private AuthUtil authUtil;
    
    @PostMapping("/user/list")
    public Result<?> getUserList(@RequestHeader("Authorization") String token) {
        // 验证管理员权限
        authUtil.requireAdmin(token);
        
        // 获取当前用户ID
        Integer currentUserId = authUtil.getUserIdFromToken(token);
        
        // 业务逻辑...
        return Result.ok();
    }
}
```

#### 方式二：从Token获取角色并手动验证

```java
@PostMapping("/report/handle")
public Result<?> handleReport(@RequestHeader("Authorization") String token) {
    Integer role = authUtil.getRoleFromToken(token);
    if (!UserRole.isAdmin(role)) {
        throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限访问");
    }
    
    // 业务逻辑...
    return Result.ok();
}
```

### 2. 在Service中使用权限检查

```java
@Service
public class AdminService {
    
    @Autowired
    private AuthUtil authUtil;
    
    @Autowired
    private TpUserService userService;
    
    public void deleteUser(Integer userId, String token) {
        // 验证管理员权限
        TpUser currentUser = authUtil.getUserFromToken(token);
        authUtil.requireAdmin(currentUser);
        
        // 业务逻辑...
    }
}
```

### 3. 检查用户角色

```java
// 检查是否为管理员
boolean isAdmin = authUtil.isAdmin(token);

// 从枚举获取角色信息
UserRole role = UserRole.getByCode(user.getRole());
String roleDesc = role.getDesc(); // "普通用户" 或 "管理员"
```

## 三、角色枚举说明

### UserRole枚举
- `USER(0, "普通用户")` - 普通用户角色
- `ADMIN(1, "管理员")` - 管理员角色

### 常用方法
- `UserRole.getByCode(Integer code)` - 根据code获取角色枚举
- `UserRole.isAdmin(Integer roleCode)` - 判断是否为管理员

## 四、JWT Token中的角色信息

登录成功后，Token中会自动包含用户角色信息：

```json
{
  "userId": 1,
  "username": "admin",
  "role": 1,  // 0=普通用户，1=管理员
  "exp": 1234567890
}
```

可以通过 `JwtUtil.getRoleFromToken(token)` 或 `AuthUtil.getRoleFromToken(token)` 获取角色。

## 五、管理员功能接口示例

以下接口需要在Controller中添加管理员权限验证：

1. **用户管理**
   - 用户列表查询
   - 用户状态修改（启用/禁用）
   - 用户删除

2. **分享大厅图片审核**
   - 图片审核列表
   - 审核通过/拒绝

3. **图片举报处理**
   - 举报列表查询
   - 处理举报（通过/拒绝）

4. **订单投诉处理**
   - 投诉列表查询
   - 处理投诉

## 六、注意事项

1. **默认角色**：新注册用户默认为普通用户（role=0）
2. **Token兼容性**：旧Token不包含角色信息时，默认返回0（普通用户）
3. **权限验证**：所有管理员功能接口必须添加权限验证，防止未授权访问
4. **数据库迁移**：执行SQL脚本前请备份数据库

