package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 实名认证请求VO
 */
@Data
public class CertifyRequest {
    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 身份证号
     */
    private String idCard;

    /**
     * 身份证正面照URL
     */
    private String idCardFront;

    /**
     * 身份证背面照URL
     */
    private String idCardBack;
}

