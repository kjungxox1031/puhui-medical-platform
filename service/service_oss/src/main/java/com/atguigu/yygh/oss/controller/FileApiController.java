package com.atguigu.yygh.oss.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.oss.service.FileService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author : xsh
 * @create : 2021-04-13 - 0:44
 * @describe:
 */
@Api(tags = "文件上传", description = "文件上传：以 form-data 方式上传图片等文件到对象存储，返回可直接访问的外链地址")
@RestController
@RequestMapping("/api/oss/file")
public class FileApiController {
    @Autowired
    private FileService fileService;
    //上传文件到阿里云oss
    @ApiOperation(value = "上传文件到 OSS", notes = "以 form-data 提交文件（字段名 file），成功后返回可直接访问的文件外链 URL，用于头像、证件照、问诊图片等场景")
    @PostMapping("fileUpload")
    public Result fileUpload(@ApiParam(name = "file", value = "待上传文件（图片等）", required = true)
                             MultipartFile file) {
        //获取上传文件
        String url = fileService.upload(file);
        return Result.ok(url);
    }
}