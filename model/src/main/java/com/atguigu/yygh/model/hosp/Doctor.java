package com.atguigu.yygh.model.hosp;

import com.atguigu.yygh.model.base.BaseMongoEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/**
 * <p>
 * Doctor
 * </p>
 *
 * @author qy
 */
@Data
@ApiModel(description = "Doctor")
@Document("Doctor")
public class Doctor extends BaseMongoEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "医院编号")
    @Indexed
    private String hoscode;

    @ApiModelProperty(value = "医院名称")
    private String hosname;

    @ApiModelProperty(value = "科室编号")
    @Indexed
    private String depcode;

    @ApiModelProperty(value = "科室名称")
    private String depname;

    @ApiModelProperty(value = "医生姓名")
    @Indexed
    private String docname;

    @ApiModelProperty(value = "职称")
    private String title;

    @ApiModelProperty(value = "擅长技能")
    private String skill;

    @ApiModelProperty(value = "医生简介")
    private String intro;

    @ApiModelProperty(value = "医生头像")
    private String avatar;

    @ApiModelProperty(value = "联系电话")
    private String phone;

    @ApiModelProperty(value = "挂号费")
    private BigDecimal amount;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "状态（1：启用，0：停用）")
    private Integer status;
}