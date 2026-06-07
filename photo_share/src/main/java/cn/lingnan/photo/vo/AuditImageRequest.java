package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 审核图片请求VO
 */
@Data
public class AuditImageRequest {
    /**
     * 图片ID
     */
    private Integer imageId;

    /**
     * 审核结果（1=审核通过，2=审核驳回）
     */
    private Integer auditStatus;

    /**
     * 审核备注（驳回时建议填写原因）
     */
    private String auditRemark;
}

