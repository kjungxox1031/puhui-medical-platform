package com.atguigu.yygh.model.hosp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 在线问诊会话消息
 */
@Data
@ApiModel(description = "问诊会话消息")
public class ConsultMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "发送方（patient：患者，doc：医生）")
    private String sender;

    @ApiModelProperty(value = "消息内容")
    private String text;

    @ApiModelProperty(value = "消息时间")
    private String time;
}