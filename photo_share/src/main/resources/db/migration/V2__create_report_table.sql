CREATE TABLE tp_report (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '举报ID',
    image_id INT NOT NULL COMMENT '被举报的图片ID',
    reporter_id INT NOT NULL COMMENT '举报人ID',
    report_type TINYINT NOT NULL DEFAULT 6 COMMENT '举报类型:1色情低俗,2暴力血腥,3违法违规,4侵权盗版,5虚假信息,6其他',
    report_reason VARCHAR(500) DEFAULT NULL COMMENT '举报原因',
    report_status TINYINT NOT NULL DEFAULT 0 COMMENT '状态:0待处理,1已处理,2已驳回',
    handler_id INT DEFAULT NULL COMMENT '处理人ID',
    handle_time DATETIME DEFAULT NULL COMMENT '处理时间',
    handle_remark VARCHAR(500) DEFAULT NULL COMMENT '处理备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_image_id (image_id),
    KEY idx_reporter_id (reporter_id),
    KEY idx_report_status (report_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图片举报表';
