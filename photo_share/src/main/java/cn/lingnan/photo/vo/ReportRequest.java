package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 举报请求VO
 */
@Data
public class ReportRequest {
    /**
     * 被举报的图片ID
     */
    private Integer imageId;

    /**
     * 举报类型：1=色情低俗，2=暴力血腥，3=违法违规，4=侵权盗版，5=虚假信息，6=其他
     */
    private Integer reportType;

    /**
     * 举报原因/详细描述（可选）
     */
    private String reportReason;
}

