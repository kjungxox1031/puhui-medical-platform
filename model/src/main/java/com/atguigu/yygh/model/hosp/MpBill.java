package com.atguigu.yygh.model.hosp;

import com.atguigu.yygh.model.base.BaseMongoEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/**
 * 小程序门诊缴费单
 */
@Data
@ApiModel(description = "小程序门诊缴费单")
@Document("MpBill")
public class MpBill extends BaseMongoEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "就诊人姓名")
    private String patient;

    @ApiModelProperty(value = "缴费单号")
    private String billId;

    @ApiModelProperty(value = "缴费项目名称")
    private String title;

    @ApiModelProperty(value = "科室名称")
    private String dept;

    @ApiModelProperty(value = "开单时间")
    private String time;

    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    @ApiModelProperty(value = "状态（待缴费、已缴费）")
    private String status;

    @ApiModelProperty(value = "缴费时间")
    private String payTime;

    @ApiModelProperty(value = "支付方式（微信支付、就诊卡余额）")
    private String payWay;

    @ApiModelProperty(value = "电子发票开票时间（缴费后开具）")
    private String invoiceTime;
}