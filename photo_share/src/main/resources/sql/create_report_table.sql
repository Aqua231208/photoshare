-- 图片举报表
CREATE TABLE `tp_report` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '举报ID（主键）',
  `image_id` int(11) NOT NULL COMMENT '被举报的图片ID（外键关联tp_image.id）',
  `reporter_id` int(11) NOT NULL COMMENT '举报人ID（外键关联tp_user.id）',
  `report_type` tinyint(4) NOT NULL DEFAULT '6' COMMENT '举报类型：1=色情低俗，2=暴力血腥，3=违法违规，4=侵权盗版，5=虚假信息，6=其他',
  `report_reason` varchar(500) DEFAULT NULL COMMENT '举报原因/详细描述',
  `report_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '举报状态：0=待处理，1=已处理，2=已驳回',
  `handler_id` int(11) DEFAULT NULL COMMENT '处理人ID（管理员，外键关联tp_user.id）',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `handle_remark` varchar(500) DEFAULT NULL COMMENT '处理备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除：0=未删除，1=已删除',
  PRIMARY KEY (`id`),
  KEY `idx_image_id` (`image_id`),
  KEY `idx_reporter_id` (`reporter_id`),
  KEY `idx_report_status` (`report_status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图片举报表';

