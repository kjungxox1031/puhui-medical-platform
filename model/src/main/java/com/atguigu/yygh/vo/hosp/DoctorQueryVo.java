package com.atguigu.yygh.vo.hosp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "DoctorQueryVo")
public class DoctorQueryVo {

    @ApiModelProperty(value = "医院编号")
    private String hoscode;

    @ApiModelProperty(value = "科室编号")
    private String depcode;

    @ApiModelProperty(value = "科室名称")
    private String depname;

    @ApiModelProperty(value = "医生姓名")
    private String docname;

    @ApiModelProperty(value = "职称")
    private String title;

    @ApiModelProperty(value = "状态（1：启用，0：停用）")
    private Integer status;
}