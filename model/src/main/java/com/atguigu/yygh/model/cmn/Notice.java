package com.atguigu.yygh.model.cmn;

import com.atguigu.yygh.model.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * <p>
 * 公告
 * </p>
 *
 * @author qy
 */
@Data
@ApiModel(description = "公告")
@TableName("notice")
public class Notice extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "公告标题")
    @TableField("title")
    private String title;

    @ApiModelProperty(value = "公告内容")
    @TableField("content")
    private String content;

    @ApiModelProperty(value = "公告类型（1：平台公告 2：停诊公告）")
    @TableField("type")
    private Integer type;

    @ApiModelProperty(value = "状态（0：未发布 1：已发布）")
    @TableField("status")
    private Integer status;

    @ApiModelProperty(value = "是否置顶（0：否 1：是）")
    @TableField("is_top")
    private Integer isTop;
}