package com.atguigu.yygh.cmn.controller;

import com.atguigu.yygh.cmn.service.DictService;
import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.model.cmn.Dict;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @author : xsh
 * @create : 2021-03-29 - 0:13
 * @describe:
 */
@Api(tags = "运营后台-数据字典管理", description = "数据字典管理：字典的导入导出、分页查询、详情查看与字典名称翻译")
@RestController
@RequestMapping("/admin/cmn/dict")
public class DictController {

    @Autowired
    private DictService dictService;

    @ApiOperation(value = "查询字典子节点", notes = "按父节点id返回下一级字典数据，传入顶级父节点（如省 id）可逐级展开省市区树")
    @GetMapping("findChildData/{id}")
    public Result findChildData(@ApiParam(name = "id", value = "父节点id，顶级节点的父id为 -1", required = true)
                                @PathVariable Long id) {
        List<Dict> list = dictService.findChlidData(id);
        return Result.ok(list);
    }

    @ApiOperation(value = "导出字典数据", notes = "导出为 Excel 文件（Content-Type: application/octet-stream），前端需以文件流方式接收")
    @GetMapping(value = "/exportData")
    public void exportData(HttpServletResponse response) {
        dictService.exportData(response);
    }

    @ApiOperation(value = "导入字典数据", notes = "接收 Excel 文件（字段 file），导入后按 dictCode + value 覆盖同名节点")
    @PostMapping("importData")
    public Result importData(@ApiParam(name = "file", value = "字典 Excel 文件", required = true)
                             MultipartFile file) {
        dictService.importDictData(file);
        return Result.ok();
    }

    @ApiOperation(value = "查询字典名称（按上级编码）", notes = "按上级字典编码 + 字典值反查中文名称，如省市区名称翻译；返回纯字符串而非 Result 包装")
    @GetMapping(value = "/getName/{parentDictCode}/{value}")
    public String getName(
            @ApiParam(name = "parentDictCode", value = "上级字典编码，如 Province", required = true)
            @PathVariable("parentDictCode") String parentDictCode,

            @ApiParam(name = "value", value = "字典值，如省份编码 110000", required = true)
            @PathVariable("value") String value) {
        return dictService.getNameByParentDictCodeAndValue(parentDictCode, value);
    }

    @ApiOperation(value = "查询字典名称（顶级编码）", notes = "不带上级编码，直接按字典值反查中文名称；返回纯字符串而非 Result 包装")
    @ApiImplicitParam(name = "value", value = "字典值", required = true, dataType = "Long", paramType = "path")
    @GetMapping(value = "/getName/{value}")
    public String getName(
            @ApiParam(name = "value", value = "字典值", required = true)
            @PathVariable("value") String value) {
        return dictService.getNameByParentDictCodeAndValue("", value);
    }

    @ApiOperation(value = "按编码查询下级节点", notes = "按字典编码（如 Hostype、CertificatesType）返回其下级字典项，用于下拉框数据源")
    @GetMapping(value = "/findByDictCode/{dictCode}")
    public Result<List<Dict>> findByDictCode(
            @ApiParam(name = "dictCode", value = "字典编码，如 Hostype（医院等级）", required = true)
            @PathVariable String dictCode) {
        List<Dict> list = dictService.findByDictCode(dictCode);
        return Result.ok(list);
    }
}