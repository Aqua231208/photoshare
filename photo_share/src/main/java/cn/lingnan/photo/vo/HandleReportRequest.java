package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 处理举报请求VO（管理员使用）
 */
@Data
public class HandleReportRequest {
    /**
     * 举报ID
     */
    private Long reportId;

    /**
     * 处理操作：1=已处理（通过），2=已驳回
     */
    private Integer handleAction;

    /**
     * 处理备注
     */
    private String handleRemark;
}

