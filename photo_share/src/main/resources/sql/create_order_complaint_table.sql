-- 订单投诉表
CREATE TABLE `tp_order_complaint` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '投诉ID（主键）',
  `order_id` int(11) NOT NULL COMMENT '被投诉的订单ID（外键关联tp_order.id）',
  `complainant_id` int(11) NOT NULL COMMENT '投诉人ID（买家，外键关联tp_user.id）',
  `respondent_id` int(11) NOT NULL COMMENT '被投诉人ID（卖家，外键关联tp_user.id）',
  `complaint_type` tinyint(4) NOT NULL DEFAULT '4' COMMENT '投诉类型：1=商品不符，2=质量问题，3=未发货，4=其他',
  `complaint_reason` varchar(500) DEFAULT NULL COMMENT '投诉原因/详细描述',
  `complaint_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '投诉状态：0=待处理，1=已处理，2=已驳回',
  `handler_id` int(11) DEFAULT NULL COMMENT '处理人ID（管理员，外键关联tp_user.id）',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `handle_remark` varchar(500) DEFAULT NULL COMMENT '处理备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除：0=未删除，1=已删除',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_complainant_id` (`complainant_id`),
  KEY `idx_respondent_id` (`respondent_id`),
  KEY `idx_complaint_status` (`complaint_status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单投诉表';

