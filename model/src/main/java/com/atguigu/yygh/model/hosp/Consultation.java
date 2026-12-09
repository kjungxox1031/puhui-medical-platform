package com.atguigu.yygh.model.hosp;

import com.atguigu.yygh.model.base.BaseMongoEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * <p>
 * Consultation
 * </p>
 *
 * @author qy
 */
@Data
@ApiModel(description = "在线问诊单")
@Document("Consultation")
public class Consultation extends BaseMongoEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "问诊单号")
    @Indexed
    private String consultNo;

    @ApiModelProperty(value = "关联的在线问诊订单号")
    @Indexed
    private String orderId;

    @ApiModelProperty(value = "用户id")
    @Indexed
    private Long userId;

    @ApiModelProperty(value = "医院编号")
    private String hoscode;

    @ApiModelProperty(value = "医院名称")
    private String hosname;

    @ApiModelProperty(value = "科室编号")
    private String depcode;

    @ApiModelProperty(value = "科室名称")
    private String depname;

    @ApiModelProperty(value = "医生姓名")
    private String docname;

    @ApiModelProperty(value = "医生职称")
    private String title;

    @ApiModelProperty(value = "就诊人姓名")
    private String patientName;

    @ApiModelProperty(value = "就诊人手机号")
    private String patientPhone;

    @ApiModelProperty(value = "性别（1：男，2：女）")
    private Integer gender;

    @ApiModelProperty(value = "年龄")
    private Integer age;

    @ApiModelProperty(value = "病情描述")
    private String symptom;

    @ApiModelProperty(value = "病情图片")
    private List<String> imageList;

    @ApiModelProperty(value = "问诊费用")
    private BigDecimal amount;

    @ApiModelProperty(value = "问诊状态（0：待接诊，1：问诊中，2：已完成，3：已取消）")
    private Integer status;

    @ApiModelProperty(value = "接诊时间")
    private Date acceptTime;

    @ApiModelProperty(value = "问诊有效期截止时间（待接诊为提交后 3 天，接诊后为回话有效期 48 小时）")
    private Date expireTime;

    @ApiModelProperty(value = "医生回复")
    private String reply;

    @ApiModelProperty(value = "取消原因")
    private String cancelReason;

    @ApiModelProperty(value = "退费状态（0：未退费，1：已退费）")
    private Integer refundStatus;

    @ApiModelProperty(value = "退费时间")
    private Date refundTime;

    @ApiModelProperty(value = "会话消息（患者提问与医生回复）")
    private List<ConsultMessage> messages;
}