package com.atguigu.yygh.vo.hosp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

@Data
@ApiModel(description = "科室导航")
public class DepartmentNavVo {

    @ApiModelProperty(value = "大科室名称")
    private String bigname;

    @ApiModelProperty(value = "大科室编号")
    private String bigcode;

    @ApiModelProperty(value = "科室列表")
    private List<DepartmentVo> depList;

}