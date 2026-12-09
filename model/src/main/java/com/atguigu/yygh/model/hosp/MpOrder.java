package com.atguigu.yygh.model.hosp;

import com.atguigu.yygh.model.base.BaseMongoEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/**
 * 小程序挂号预约记录
 */
@Data
@ApiModel(description = "小程序挂号预约记录")
@Document("MpOrder")
public class MpOrder extends BaseMongoEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "就诊人姓名")
    private String patient;

    @ApiModelProperty(value = "挂号单号")
    private String orderId;

    @ApiModelProperty(value = "科室名称")
    private String dept;

    @ApiModelProperty(value = "医生姓名")
    private String doctor;

    @ApiModelProperty(value = "时段（am：上午 pm：下午 online：在线问诊）")
    private String period;

    @ApiModelProperty(value = "就诊日期（yyyyMMdd）")
    private String slotDate;

    @ApiModelProperty(value = "挂号费")
    private BigDecimal fee;

    @ApiModelProperty(value = "状态（已预约、已取消、已完成）")
    private String status;

    @ApiModelProperty(value = "预约账号")
    private String account;

    @ApiModelProperty(value = "关联缴费单号")
    private String billId;

    @ApiModelProperty(value = "就诊类型（offline：线下门诊 online：在线问诊）")
    private String visitType;
}