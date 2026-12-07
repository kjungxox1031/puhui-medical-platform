package com.atguigu.yygh.common.exception;

import com.atguigu.yygh.common.result.Result;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author : xsh
 * @create : 2021-03-27 - 19:04
 * @describe:
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result error(Exception e) {
        e.printStackTrace();
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String rawMsg = cause.getMessage() != null ? cause.getMessage() : "系统异常";
        return Result.fail().message("操作失败：" + translateDbError(rawMsg));
    }

    private String translateDbError(String rawMsg) {
        // 1. 字段长度超限：Data too long for column 'xxx'
        if (rawMsg.contains("Data too long for column")) {
            String col = extractBetween(rawMsg, "column '", "'");
            return mapColumnName(col) + "输入内容过长，超出数据库长度限制";
        }
        // 2. 唯一键/主键重复：Duplicate entry 'xxx' for key 'xxx'
        if (rawMsg.contains("Duplicate entry")) {
            String val = extractBetween(rawMsg, "Duplicate entry '", "'");
            return "数据重复（" + val + " 已存在），请勿重复添加";
        }
        // 3. 必填字段为空：Column 'xxx' cannot be null
        if (rawMsg.contains("cannot be null")) {
            String col = extractBetween(rawMsg, "Column '", "'");
            return mapColumnName(col) + "不能为空";
        }
        // 4. 数据库连接失败
        if (rawMsg.contains("Communications link failure") || rawMsg.contains("Access denied")) {
            return "数据库连接异常，请检查 MySQL 服务状态";
        }
        return rawMsg;
    }

    private String extractBetween(String text, String start, String end) {
        int s = text.indexOf(start);
        if (s == -1) return "";
        s += start.length();
        int e = text.indexOf(end, s);
        return e == -1 ? "" : text.substring(s, e);
    }

    private String mapColumnName(String col) {
        switch (col) {
            case "hosname": return "医院名称";
            case "hoscode": return "医院编号";
            case "api_url": return "API基础路径";
            case "contacts_name": return "联系人姓名";
            case "contacts_phone": return "联系人手机";
            default: return "字段[" + col + "]";
        }
    }

    /**
     * 自定义异常处理方法
     * @param e
     * @return
     */
    @ExceptionHandler(YyghException.class)
    @ResponseBody
    public Result error(YyghException e){
        return Result.build(e.getCode(), e.getMessage());
    }

}
