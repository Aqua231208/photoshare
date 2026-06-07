# PhotoShare 接口测试文档

## 接口文档入口

启动后端后访问 Swagger/Knife4j 可视化文档：

```
http://localhost:8080/doc.html
```

以下为完整的接口测试用例，按业务流程编排，可直接用于 Postman/Apifox 导入。

---

## 全局说明

### 基础地址

```
开发环境: http://localhost:8080
生产环境: https://your-domain.com
```

### 统一响应格式

```json
{
  "code": 200,       // 200=成功, 400=参数错误, 401=未登录, 403=无权限, 404=不存在, 500=服务端错误
  "message": "操作成功",
  "data": {}          // 具体数据，可能为 null
}
```

### 认证方式

登录后获取 Token，后续所有需认证的接口在请求头中携带：

```
Authorization: Bearer <token>
```

### 分页参数

所有列表接口使用统一分页参数：

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| pageNum | Integer | 1 | 页码 |
| pageSize | Integer | 20 | 每页条数 |

---

## 一、用户模块 `/api/v1/user`

### 1.1 用户注册

```
POST /api/v1/user/register
Content-Type: application/json
```

**请求体:**

```json
{
  "username": "testUser",
  "password": "Test1234",
  "phone": "13800138000",
  "email": "test@example.com"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 2-20位，中文/字母/数字/下划线 |
| password | String | 是 | 8-20位，必须包含大小写字母+数字 |
| phone | String | 是 | 11位有效手机号 |
| email | String | 否 | 邮箱格式 |

**响应示例:**

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "userId": 1,
    "username": "testUser",
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

**测试用例:**

| 用例 | 输入 | 预期 |
|------|------|------|
| 正常注册 | 合法参数 | code=200, 返回 userId+token |
| 用户名重复 | 已存在的 username | code=400, "用户名已存在" |
| 密码格式错误 | password="123" | code=400, "密码格式不正确" |
| 手机号格式错误 | phone="12345" | code=400, "手机号格式不正确" |
| 限流测试 | 1分钟内注册 4 次 | code=500, "请求过于频繁" |

---

### 1.2 用户登录

```
POST /api/v1/user/login
Content-Type: application/json
```

**请求体:**

```json
{
  "loginType": 2,
  "username": "testUser",
  "password": "Test1234"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| loginType | Integer | 是 | 1=手机号+密码, 2=用户名+密码 |
| username | String | loginType=2 时必填 | 用户名 |
| phone | String | loginType=1 时必填 | 手机号 |
| password | String | 是 | 密码 |

**响应示例:**

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "userId": 1,
    "username": "testUser",
    "avatar": "http://...",
    "role": 0,
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

**测试用例:**

| 用例 | 输入 | 预期 |
|------|------|------|
| 用户名登录 | loginType=2, 正确用户名密码 | code=200 |
| 手机号登录 | loginType=1, 正确手机号密码 | code=200 |
| 密码错误 | 正确用户名+错误密码 | code=400, "用户名或密码错误" |
| 账号禁用 | 被禁用账号 | code=403, "账号已被禁用" |
| 限流测试 | 1分钟内登录 11 次 | code=500, "请求过于频繁" |

---

### 1.3 获取个人信息

```
GET /api/v1/user/info
Authorization: Bearer <token>
```

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "userId": 1,
    "username": "testUser",
    "avatar": "http://...",
    "phone": "138****8000",
    "email": "test@example.com",
    "realName": null,
    "isCertified": 0,
    "role": 0,
    "userDesc": null,
    "createTime": "2026-06-01 10:00:00"
  }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 已登录 | code=200, 手机号脱敏显示 |
| 未登录(无Token) | code=401 |
| Token过期 | code=401, "Token已过期或无效" |

---

### 1.4 更新个人信息

```
POST /api/v1/user/update
Authorization: Bearer <token>
Content-Type: application/json
```

**请求体:**

```json
{
  "username": "newUsername",
  "userDesc": "个人简介",
  "email": "new@example.com"
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 更新用户名 | code=200 |
| 用户名已被占用 | code=400, "用户名已被使用" |

---

### 1.5 上传头像

```
POST /api/v1/user/avatar/upload
Authorization: Bearer <token>
Content-Type: multipart/form-data
```

**表单字段:**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| avatarFile | File | 是 | jpg/jpeg/png, 最大 2MB |

**响应示例:**

```json
{
  "code": 200,
  "data": { "avatarUrl": "http://192.168.132.100:9000/avatars/avatar/2026/06/05/xxx.jpg" }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 上传合法图片 | code=200, 返回 avatarUrl |
| 文件超 2MB | code=400 |
| 非图片格式(gif) | code=400, "头像格式不支持" |

---

### 1.6 实名认证

```
POST /api/v1/user/certify
Authorization: Bearer <token>
Content-Type: application/json
```

**请求体:**

```json
{
  "realName": "张三",
  "idCard": "110101199001011234",
  "idCardFront": "http://...",
  "idCardBack": "http://..."
}
```

---

## 二、图片大厅 `/api/v1/hall`

### 2.1 获取大厅图片列表

```
GET /api/v1/hall/image/list?pageNum=1&pageSize=20
```

**参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| keyword | String | 否 | 搜索关键词(MySQL LIKE) |
| isFree | Integer | 否 | 0=全部, 1=免费, 2=收费 |
| sortType | Integer | 否 | 1=最新, 2=最热收藏, 3=最热浏览 |
| priceMin | Double | 否 | 最低价格 |
| priceMax | Double | 否 | 最高价格 |
| pageNum | Integer | 否 | 页码(默认 1) |
| pageSize | Integer | 否 | 每页条数(默认 20) |

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "imageId": 1,
        "thumbUrl": "http://...",
        "title": "日落海滩",
        "tags": "风景,日落,海滩",
        "price": 0.00,
        "authorId": 1,
        "authorName": "摄影师小王",
        "authorAvatar": "http://...",
        "viewCount": 1520,
        "collectCount": 86
      }
    ],
    "total": 100,
    "pages": 5
  }
}
```

---

### 2.2 全文搜索（Elasticsearch）

```
GET /api/v1/hall/image/search?keyword=日落海滩&sortType=1&pageNum=1&pageSize=20
```

**说明:** 使用 ES IK 分词搜索，支持中文分词 + 高亮。ES 不可用时自动回退 MySQL。

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "total": 12,
    "list": [
      {
        "imageId": 5,
        "thumbUrl": "http://...",
        "title": "<em>日落</em><em>海滩</em>风景",
        "tags": "风景,日落,海滩",
        "price": 9.90,
        "authorId": 2,
        "authorName": "摄影师小李",
        "authorAvatar": "http://...",
        "viewCount": 320,
        "collectCount": 45
      }
    ]
  }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 中文分词搜索 | 返回匹配结果，标题高亮 |
| ES 不可用 | 自动回退 MySQL LIKE，正常返回 |
| 搜索"不存在的xxx" | total=0, list=[] |

---

### 2.3 搜索建议（自动补全）

```
GET /api/v1/hall/image/suggest?prefix=日落&limit=5
```

**响应示例:**

```json
{
  "code": 200,
  "data": ["日落海滩风景", "日落山景", "日落海岸", "日落城市", "日落夕阳"]
}
```

---

### 2.4 图片详情

```
GET /api/v1/hall/image/detail?imageId=1
Authorization: Bearer <token>   (可选)
```

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "imageId": 1,
    "thumbUrl": "http://...",
    "originalUrl": "http://...",
    "title": "日落海滩",
    "desc": "黄昏时分在三亚拍摄",
    "tags": "风景,日落,海滩",
    "price": 0.00,
    "viewCount": 1521,
    "collectCount": 86,
    "sellCount": 5,
    "createTime": "2026-06-01 10:00:00",
    "author": {
      "userId": 1,
      "username": "摄影师小王",
      "avatar": "http://...",
      "isCertified": 1
    },
    "isCollect": true,
    "originalUrl": "http://..."
  }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 未登录查看 | code=200, isCollect=false, originalUrl=null(收费图) |
| 已登录查看 | code=200, 正确返回 isCollect 状态 |
| 查看免费图 | originalUrl 有值 |
| 查看已购买图 | originalUrl 有值 |
| 图片不存在/未审核 | code=404 |
| 浏览量变化 | 每次查看 viewCount +1 |

---

## 三、图片模块 `/api/v1/image`

### 3.1 上传图片

```
POST /api/v1/image/upload
Authorization: Bearer <token>
Content-Type: multipart/form-data
```

**表单字段:**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| imageFile | File | 是 | jpg/jpeg/png/raw, 最大 20MB |
| albumId | Integer | 是 | 所属相册 ID |
| title | String | 是 | 2-100 位 |
| desc | String | 否 | 图片描述 |
| tags | String | 否 | 标签，逗号分隔，最多 5 个 |
| price | Double | 是 | 价格，0=免费 |
| isShare | Integer | 是 | 是否分享至大厅(0/1) |

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "imageId": 15,
    "originalUrl": "http://...",
    "thumbUrl": "http://...",
    "auditStatus": 0
  }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 正常上传 | code=200, 自动生成缩略图 |
| 标题不足 2 字 | code=400 |
| 标签超 5 个 | code=400 |
| 文件超 20MB | code=400 |
| 不支持格式(gif) | code=400 |
| 负价格 | code=400 |

---

### 3.2 编辑图片

```
POST /api/v1/image/update
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "imageId": 15,
  "title": "新标题",
  "desc": "新描述",
  "tags": "新标签",
  "price": 9.90,
  "isShare": 1
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 编辑自己的图 | code=200 |
| 编辑他人的图 | code=403, "无权限操作此图片" |

---

### 3.3 删除图片

```
POST /api/v1/image/delete?imageId=15
Authorization: Bearer <token>
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 删除自己的图 | code=200, 软删除 |
| 删除他人的图 | code=403 |

---

### 3.4 下载图片

```
GET /api/v1/image/download?imageId=1
Authorization: Bearer <token>
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 下载免费图 | 返回图片二进制流 |
| 下载已购买图 | 返回图片二进制流 |
| 下载未购买收费图 | code=403, "请先购买" |

---

## 四、相册模块 `/api/v1/album`

### 4.1 创建相册

```
POST /api/v1/album/create
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "name": "我的风景照",
  "desc": "旅行拍摄的风景",
  "privacy": 1
}
```

### 4.2 获取相册列表

```
GET /api/v1/album/list
Authorization: Bearer <token>
```

### 4.3 获取相册内图片列表

```
GET /api/v1/album/image/list?albumId=1&pageNum=1&pageSize=20
```

### 4.4 编辑/删除相册

```
POST /api/v1/album/update
POST /api/v1/album/delete?albumId=1
```

---

## 五、订单模块 `/api/v1/order`

### 5.1 创建订单

```
POST /api/v1/order/create?imageId=1
Authorization: Bearer <token>
```

**响应示例:**

```json
{
  "code": 200,
  "data": {
    "orderId": 1,
    "orderNo": "2026060510300012345678",
    "amount": 9.90,
    "expireTime": "2026-06-06 10:30:00",
    "countdown": 86400
  }
}
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 购买他人收费图 | code=200, 订单状态=待支付 |
| 购买免费图 | code=200, 订单状态=已支付 |
| 购买自己的图 | code=403, "不能购买自己的图片" |
| 重复下单(未支付) | 返回已有待支付订单 |

---

### 5.2 支付订单

```
POST /api/v1/order/pay?orderId=1&payType=1
Authorization: Bearer <token>
```

**测试用例:**

| 用例 | 预期 |
|------|------|
| 支付待支付订单 | code=200, 支付成功 |
| 支付已取消订单 | code=400, "订单状态已变更" |
| 支付他人订单 | code=403 |

---

### 5.3 取消订单

```
POST /api/v1/order/cancel?orderId=1
Authorization: Bearer <token>
```

---

### 5.4 订单列表

```
GET /api/v1/order/list?orderType=0&pageNum=1&pageSize=20
Authorization: Bearer <token>
```

| orderType | 说明 |
|-----------|------|
| 0 | 待支付 |
| 1 | 我卖出的 |
| 2 | 我买到的 |
| 3 | 待评价 |

### 5.5 订单详情

```
GET /api/v1/order/detail?orderId=1
Authorization: Bearer <token>
```

---

## 六、订单超时自动取消（RabbitMQ）

### 测试方法

```
1. 创建收费图片订单 → 订单状态=0(待支付)
2. 等待 24 小时(或临时改 RabbitMQConfig 中 TTL 为 60000ms)
3. 检查订单状态 → 自动变为 2(已取消)
```

**验证:**

```sql
SELECT * FROM tp_order WHERE id = 1;
-- order_status 应为 2
```

---

## 七、聊天模块 `/api/v1/chat`

### 7.1 发送消息

```
POST /api/v1/chat/send
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "recvUserId": 2,
  "msgType": 1,
  "content": "你好，我对你的图片感兴趣"
}
```

| msgType | 说明 |
|---------|------|
| 1 | 文本消息 |
| 2 | 图片卡片 |
| 3 | 订单卡片 |

### 7.2 发送图片卡片

```
POST /api/v1/chat/send/image?recvUserId=2&imageId=1
Authorization: Bearer <token>
```

### 7.3 获取聊天消息列表

```
GET /api/v1/chat/list?targetUserId=2&pageNum=1&pageSize=20
Authorization: Bearer <token>
```

### 7.4 获取会话列表

```
GET /api/v1/chat/session/list
Authorization: Bearer <token>
```

### 7.5 标记已读

```
POST /api/v1/chat/read?targetUserId=2
Authorization: Bearer <token>
```

---

## 八、WebSocket 实时通信

### 连接

```
ws://localhost:8080/ws/chat
```

### 认证

连接后首条消息发送：

```json
{ "type": "AUTH", "data": "<token>" }
```

成功响应：

```json
{ "type": "PONG", "data": "认证成功" }
```

### 心跳

```json
{ "type": "PING", "data": null }
```

### 接收新消息推送

```json
{
  "type": "NEW_MESSAGE",
  "data": {
    "msgId": 1,
    "sendUserId": 2,
    "sendUsername": "卖家小王",
    "sendAvatar": "http://...",
    "recvUserId": 1,
    "msgType": 1,
    "content": "你好",
    "isRead": 0,
    "sendTime": "2026-06-05 10:30:00"
  }
}
```

### 接收未读数量更新

```json
{ "type": "UNREAD_COUNT", "data": 5 }
```

---

## 九、收藏 `/api/v1/collect`

### 测试用例

| 用例 | 方法 | 预期 |
|------|------|------|
| 收藏图片 | `POST /collect/add?imageId=1` | code=200, collectCount +1(原子) |
| 重复收藏 | `POST /collect/add?imageId=1` | code=200, 幂等不报错 |
| 取消收藏 | `POST /collect/remove?imageId=1` | code=200, collectCount -1(原子) |
| 获取收藏列表 | `GET /collect/list?pageNum=1` | code=200 |

---

## 十、浏览记录 `/api/v1/browse`

| 用例 | 方法 | 预期 |
|------|------|------|
| 记录浏览 | `POST /browse/record?imageId=1` | code=200, 重复浏览更新时间不插入新记录 |
| 获取浏览列表 | `GET /browse/list?pageNum=1` | code=200, 按图去重 |

---

## 十一、评论 `/api/v1/comment`

| 用例 | 方法 | 预期 |
|------|------|------|
| 添加评论 | `POST /comment/add?imageId=1&content=拍得真好` | code=200 |
| 获取评论列表 | `GET /comment/list?imageId=1&pageNum=1` | code=200 |
| 删除自己的评论 | `DELETE /comment/delete?commentId=1` | code=200 |
| 删除他人的评论 | `DELETE /comment/delete?commentId=1` | code=403 或 无效果 |

---

## 十二、举报 `/api/v1/report`

```
POST /api/v1/report/submit
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "imageId": 1,
  "reportType": 1,
  "reportReason": "含有色情内容"
}
```

| reportType | 说明 |
|------------|------|
| 1 | 色情低俗 |
| 2 | 暴力血腥 |
| 3 | 违法违规 |
| 4 | 侵权盗版 |
| 5 | 虚假信息 |
| 6 | 其他 |

---

## 十三、投诉 `/api/v1/complaint`

```
POST /api/v1/complaint/submit
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "orderId": 1,
  "complaintType": 2,
  "complaintReason": "下载的图片质量很差"
}
```

| complaintType | 说明 |
|---------------|------|
| 1 | 商品不符 |
| 2 | 质量问题 |
| 3 | 未发货 |
| 4 | 其他 |

---

## 十四、管理员接口 `/api/v1/admin`

> 需要管理员权限（用户 role=1），请求头带 `Authorization: Bearer <admin-token>`

### 14.1 管理员登录

```
POST /api/v1/admin/login
Content-Type: application/json
```

```json
{ "loginType": 2, "username": "admin", "password": "Admin1234" }
```

> 后端强制校验 role=1，普通用户调用返回 403

### 14.2 用户管理

| 接口 | 方法 | 说明 |
|------|------|------|
| `/admin/user/list` | GET | 用户列表(支持搜索/筛选) |
| `/admin/user/status` | POST | 启用/禁用用户 `?userId=1&status=0` |
| `/admin/user/delete` | POST | 删除用户 `?userId=1` |

### 14.3 图片审核

| 接口 | 方法 | 说明 |
|------|------|------|
| `/admin/image/audit/list` | GET | 待审核图片列表 |
| `/admin/image/audit` | POST | 审核图片 `{"imageId":1,"auditStatus":1,"auditRemark":"通过"}` |
| `/admin/image/reindex` | POST | 全量重建 ES 索引 |

### 14.4 举报/投诉处理

| 接口 | 方法 | 说明 |
|------|------|------|
| `/admin/report/list` | GET | 举报列表 |
| `/admin/report/handle` | POST | 处理举报 |
| `/admin/complaint/list` | GET | 投诉列表 |
| `/admin/complaint/handle` | POST | 处理投诉 |

---

## 完整测试流程

### 场景：用户注册 → 上传图片 → 分享大厅 → 被购买 → 实时聊天

```
1. 卖家注册
   POST /api/v1/user/register
   → 获取 token_seller

2. 买家注册
   POST /api/v1/user/register
   → 获取 token_buyer

3. 卖家上传图片
   POST /api/v1/image/upload (token_seller)
   → 获取 imageId=1

4. 管理员审核通过(或数据库直接改)
   UPDATE tp_image SET audit_status = 1 WHERE id = 1;

5. 买家搜索图片
   GET /api/v1/hall/image/search?keyword=风景 (token_buyer)
   → 找到图片

6. 买家查看详情
   GET /api/v1/hall/image/detail?imageId=1 (token_buyer)
   → 浏览量+1

7. 买家收藏
   POST /api/v1/collect/add?imageId=1 (token_buyer)
   → 收藏量+1

8. 买家下单
   POST /api/v1/order/create?imageId=1 (token_buyer)
   → 获取 orderId=1

9. 买家支付
   POST /api/v1/order/pay?orderId=1&payType=1 (token_buyer)
   → 支付成功，销量+1

10. 买家下载
    GET /api/v1/image/download?imageId=1 (token_buyer)
    → 下载成功

11. 买家联系卖家
    POST /api/v1/chat/send (token_buyer)
    {"recvUserId": <sellerId>, "msgType": 1, "content": "你好"}
    → 卖家 WebSocket 实时收到推送

12. 买家评价(如有评价功能)
    → 完成交易闭环
```

---

## Postman 导入

将以下 JSON 保存为文件后导入 Postman：

*(Knife4j 支持导出 OpenAPI JSON，访问 `http://localhost:8080/v3/api-docs` 获取完整规范)*

## 错误码速查

| code | 说明 |
|------|------|
| 200 | 成功 |
| 400 | 参数错误 |
| 401 | 未登录 / Token 失效 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |
