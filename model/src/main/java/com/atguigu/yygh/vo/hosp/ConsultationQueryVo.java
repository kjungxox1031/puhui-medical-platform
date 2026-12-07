package com.atguigu.yygh.vo.hosp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "ConsultationQueryVo")
public class ConsultationQueryVo {

    @ApiModelProperty(value = "问诊单号")
    private String consultNo;

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "医院编号")
    private String hoscode;

    @ApiModelProperty(value = "医院名称")
    private String hosname;

    @ApiModelProperty(value = "科室名称")
    private String depname;

    @ApiModelProperty(value = "医生姓名")
    private String docname;

    @ApiModelProperty(value = "就诊人姓名")
    private String patientName;

    @ApiModelProperty(value = "问诊状态（0：待接诊，1：问诊中，2：已完成，3：已取消）")
    private Integer status;
}