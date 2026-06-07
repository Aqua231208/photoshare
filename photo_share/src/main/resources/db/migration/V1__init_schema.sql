-- PhotoShare 初始表结构
-- 用户表
CREATE TABLE tp_user (
    id INT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    avatar VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
    password VARCHAR(200) NOT NULL COMMENT '密码(BCrypt)',
    phone VARCHAR(20) NOT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    real_name VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    id_card VARCHAR(200) DEFAULT NULL COMMENT '身份证号(加密)',
    is_certified TINYINT NOT NULL DEFAULT 0 COMMENT '实名认证:0未认证,1已认证',
    user_desc VARCHAR(500) DEFAULT NULL COMMENT '用户简介',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态:0禁用,1正常',
    role TINYINT NOT NULL DEFAULT 0 COMMENT '角色:0普通用户,1管理员',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除:0否,1是',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 相册表
CREATE TABLE tp_album (
    id INT NOT NULL AUTO_INCREMENT COMMENT '相册ID',
    user_id INT NOT NULL COMMENT '所属用户ID',
    name VARCHAR(100) NOT NULL COMMENT '相册名称',
    `desc` VARCHAR(500) DEFAULT NULL COMMENT '相册描述',
    privacy TINYINT NOT NULL DEFAULT 0 COMMENT '隐私:0仅自己,1公开',
    pic_count INT NOT NULL DEFAULT 0 COMMENT '图片数量',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='相册表';

-- 图片表
CREATE TABLE tp_image (
    id INT NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    user_id INT NOT NULL COMMENT '上传者ID',
    album_id INT NOT NULL COMMENT '所属相册ID',
    title VARCHAR(200) NOT NULL COMMENT '图片标题',
    `desc` VARCHAR(2000) DEFAULT NULL COMMENT '详细描述',
    tags VARCHAR(500) DEFAULT NULL COMMENT '标签(逗号分隔)',
    original_url VARCHAR(500) NOT NULL COMMENT '原图URL',
    thumb_url VARCHAR(500) DEFAULT NULL COMMENT '缩略图URL',
    price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '价格(0=免费)',
    is_share TINYINT NOT NULL DEFAULT 0 COMMENT '是否分享至大厅',
    audit_status TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态:0待审,1通过,2驳回',
    audit_remark VARCHAR(500) DEFAULT NULL COMMENT '审核备注',
    view_count INT NOT NULL DEFAULT 0 COMMENT '浏览量',
    collect_count INT NOT NULL DEFAULT 0 COMMENT '收藏量',
    sell_count INT NOT NULL DEFAULT 0 COMMENT '销量',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_album_id (album_id),
    KEY idx_is_share (is_share),
    KEY idx_audit_status (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图片表';

-- 订单表
CREATE TABLE tp_order (
    id INT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no VARCHAR(32) NOT NULL COMMENT '订单号',
    buyer_id INT NOT NULL COMMENT '买家ID',
    seller_id INT NOT NULL COMMENT '卖家ID',
    image_id INT NOT NULL COMMENT '图片ID',
    amount DECIMAL(10,2) NOT NULL COMMENT '金额',
    order_status TINYINT NOT NULL DEFAULT 0 COMMENT '状态:0待支付,1已支付,2已取消',
    pay_time DATETIME DEFAULT NULL COMMENT '支付时间',
    expire_time DATETIME DEFAULT NULL COMMENT '过期时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_buyer_id (buyer_id),
    KEY idx_seller_id (seller_id),
    KEY idx_image_id (image_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 聊天消息表
CREATE TABLE tp_chat_msg (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    send_user_id INT NOT NULL COMMENT '发送者ID',
    recv_user_id INT NOT NULL COMMENT '接收者ID',
    msg_type TINYINT NOT NULL DEFAULT 1 COMMENT '类型:1文本,2图片卡片,3订单卡片',
    content TEXT COMMENT '消息内容',
    relate_id INT DEFAULT NULL COMMENT '关联ID(图片/订单)',
    is_read TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读',
    send_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_send_recv (send_user_id, recv_user_id),
    KEY idx_recv_read (recv_user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息表';

-- 评论表
CREATE TABLE tp_comment (
    id INT NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    user_id INT NOT NULL COMMENT '评论者ID',
    image_id INT NOT NULL COMMENT '图片ID',
    content VARCHAR(1000) NOT NULL COMMENT '评论内容',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_image_id (image_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 收藏表
CREATE TABLE tp_collection (
    id INT NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    user_id INT NOT NULL COMMENT '用户ID',
    image_id INT NOT NULL COMMENT '图片ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_image (user_id, image_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- 浏览历史表
CREATE TABLE tp_browse (
    id INT NOT NULL AUTO_INCREMENT COMMENT '浏览ID',
    user_id INT NOT NULL COMMENT '用户ID',
    image_id INT NOT NULL COMMENT '图片ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_image_id (image_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='浏览历史表';

-- 评价表
CREATE TABLE tp_evaluation (
    id INT NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    order_id INT NOT NULL COMMENT '订单ID',
    buyer_id INT NOT NULL COMMENT '买家ID',
    seller_id INT NOT NULL COMMENT '卖家ID',
    score TINYINT NOT NULL DEFAULT 5 COMMENT '评分1-5',
    content VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';
