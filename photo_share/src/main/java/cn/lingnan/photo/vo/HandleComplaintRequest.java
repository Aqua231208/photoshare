package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 处理投诉请求VO
 */
@Data
public class HandleComplaintRequest {
    /**
     * 投诉ID
     */
    private Long complaintId;

    /**
     * 处理操作（1=处理通过，2=驳回投诉）
     */
    private Integer handleAction;

    /**
     * 处理备注
     */
    private String handleRemark;
}

