package com.atguigu.yygh.model.hosp;

import com.atguigu.yygh.model.base.BaseMongoEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;

/**
 * 小程序检查检验报告
 */
@Data
@ApiModel(description = "小程序检查检验报告")
@Document("MpReport")
public class MpReport extends BaseMongoEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "就诊人姓名")
    private String patient;

    @ApiModelProperty(value = "报告单号")
    private String reportId;

    @ApiModelProperty(value = "报告名称")
    private String title;

    @ApiModelProperty(value = "报告状态")
    private String status;

    @ApiModelProperty(value = "科室名称")
    private String deptName;

    @ApiModelProperty(value = "医生姓名")
    private String doctor;

    @ApiModelProperty(value = "报告时间")
    private String reportTime;

    @ApiModelProperty(value = "诊断/检验提示")
    private String conclusion;

    @ApiModelProperty(value = "检验明细")
    private List<Item> items;

    @Data
    @ApiModel(description = "检验明细项")
    public static class Item implements Serializable {

        private static final long serialVersionUID = 1L;

        @ApiModelProperty(value = "项目名称")
        private String name;

        @ApiModelProperty(value = "结果")
        private String value;

        @ApiModelProperty(value = "单位")
        private String unit;

        @ApiModelProperty(value = "参考区间")
        private String ref;

        @ApiModelProperty(value = "偏高偏低标记（↑/↓）")
        private String flag;
    }
}