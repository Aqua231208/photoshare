package cn.lingnan.photo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 订单投诉表
 * @TableName tp_order_complaint
 */
@TableName(value ="tp_order_complaint")
@Data
public class TpOrderComplaint {
    /**
     * 投诉ID（主键）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 被投诉的订单ID（外键关联tp_order.id）
     */
    private Integer orderId;

    /**
     * 投诉人ID（买家，外键关联tp_user.id）
     */
    private Integer complainantId;

    /**
     * 被投诉人ID（卖家，外键关联tp_user.id）
     */
    private Integer respondentId;

    /**
     * 投诉类型：1=商品不符，2=质量问题，3=未发货，4=其他
     */
    private Integer complaintType;

    /**
     * 投诉原因/详细描述
     */
    private String complaintReason;

    /**
     * 投诉状态：0=待处理，1=已处理，2=已驳回
     */
    private Integer complaintStatus;

    /**
     * 处理人ID（管理员，外键关联tp_user.id）
     */
    private Integer handlerId;

    /**
     * 处理时间
     */
    private Date handleTime;

    /**
     * 处理备注
     */
    private String handleRemark;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否删除：0=未删除，1=已删除
     */
    private Integer isDeleted;

    @Override
    public boolean equals(Object that) {
        if (this == that) {
            return true;
        }
        if (that == null) {
            return false;
        }
        if (getClass() != that.getClass()) {
            return false;
        }
        TpOrderComplaint other = (TpOrderComplaint) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
            && (this.getOrderId() == null ? other.getOrderId() == null : this.getOrderId().equals(other.getOrderId()))
            && (this.getComplainantId() == null ? other.getComplainantId() == null : this.getComplainantId().equals(other.getComplainantId()))
            && (this.getRespondentId() == null ? other.getRespondentId() == null : this.getRespondentId().equals(other.getRespondentId()))
            && (this.getComplaintType() == null ? other.getComplaintType() == null : this.getComplaintType().equals(other.getComplaintType()))
            && (this.getComplaintReason() == null ? other.getComplaintReason() == null : this.getComplaintReason().equals(other.getComplaintReason()))
            && (this.getComplaintStatus() == null ? other.getComplaintStatus() == null : this.getComplaintStatus().equals(other.getComplaintStatus()))
            && (this.getHandlerId() == null ? other.getHandlerId() == null : this.getHandlerId().equals(other.getHandlerId()))
            && (this.getHandleTime() == null ? other.getHandleTime() == null : this.getHandleTime().equals(other.getHandleTime()))
            && (this.getHandleRemark() == null ? other.getHandleRemark() == null : this.getHandleRemark().equals(other.getHandleRemark()))
            && (this.getCreateTime() == null ? other.getCreateTime() == null : this.getCreateTime().equals(other.getCreateTime()))
            && (this.getUpdateTime() == null ? other.getUpdateTime() == null : this.getUpdateTime().equals(other.getUpdateTime()))
            && (this.getIsDeleted() == null ? other.getIsDeleted() == null : this.getIsDeleted().equals(other.getIsDeleted()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getOrderId() == null) ? 0 : getOrderId().hashCode());
        result = prime * result + ((getComplainantId() == null) ? 0 : getComplainantId().hashCode());
        result = prime * result + ((getRespondentId() == null) ? 0 : getRespondentId().hashCode());
        result = prime * result + ((getComplaintType() == null) ? 0 : getComplaintType().hashCode());
        result = prime * result + ((getComplaintReason() == null) ? 0 : getComplaintReason().hashCode());
        result = prime * result + ((getComplaintStatus() == null) ? 0 : getComplaintStatus().hashCode());
        result = prime * result + ((getHandlerId() == null) ? 0 : getHandlerId().hashCode());
        result = prime * result + ((getHandleTime() == null) ? 0 : getHandleTime().hashCode());
        result = prime * result + ((getHandleRemark() == null) ? 0 : getHandleRemark().hashCode());
        result = prime * result + ((getCreateTime() == null) ? 0 : getCreateTime().hashCode());
        result = prime * result + ((getUpdateTime() == null) ? 0 : getUpdateTime().hashCode());
        result = prime * result + ((getIsDeleted() == null) ? 0 : getIsDeleted().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", orderId=").append(orderId);
        sb.append(", complainantId=").append(complainantId);
        sb.append(", respondentId=").append(respondentId);
        sb.append(", complaintType=").append(complaintType);
        sb.append(", complaintReason=").append(complaintReason);
        sb.append(", complaintStatus=").append(complaintStatus);
        sb.append(", handlerId=").append(handlerId);
        sb.append(", handleTime=").append(handleTime);
        sb.append(", handleRemark=").append(handleRemark);
        sb.append(", createTime=").append(createTime);
        sb.append(", updateTime=").append(updateTime);
        sb.append(", isDeleted=").append(isDeleted);
        sb.append("]");
        return sb.toString();
    }
}