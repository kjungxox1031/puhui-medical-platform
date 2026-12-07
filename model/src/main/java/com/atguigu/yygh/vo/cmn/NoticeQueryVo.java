package com.atguigu.yygh.vo.cmn;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * <p>
 * 公告查询对象
 * </p>
 *
 * @author qy
 */
@Data
@ApiModel(description = "公告查询对象")
public class NoticeQueryVo {

    @ApiModelProperty(value = "标题关键字")
    private String title;

    @ApiModelProperty(value = "公告类型（1：平台公告 2：停诊公告）")
    private Integer type;

    @ApiModelProperty(value = "状态（0：未发布 1：已发布）")
    private Integer status;
}