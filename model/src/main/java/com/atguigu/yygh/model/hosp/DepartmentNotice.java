package com.atguigu.yygh.model.hosp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@ApiModel(description = "科室动态")
public class DepartmentNotice implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "动态标题")
    private String title;

    @ApiModelProperty(value = "动态内容")
    private String content;

    @ApiModelProperty(value = "发布时间")
    private Date createTime;

}