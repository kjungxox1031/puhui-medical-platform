package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.MD5;
import com.atguigu.yygh.hosp.service.HospitalSetService;
import com.atguigu.yygh.model.hosp.HospitalSet;
import com.atguigu.yygh.vo.hosp.HospitalSetQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Random;

/**
 * @author : xsh
 * @create : 2021-03-26 - 23:09
 * @describe:
 */
@Api(tags = "运营后台-医院设置管理", description = "医院对接配置管理：医院设置的分页查询、详情、新增修改、批量删除、启停用与签名密钥下发")
@RestController
@RequestMapping("/admin/hosp/hospitalSet")
public class HospitalSetController {

    //注入service
    @Autowired
    private HospitalSetService hospitalSetService;

    //1 查询医院设置表所有信息
    @ApiOperation(value = "查询全部医院设置", notes = "不分页，一次性返回所有医院设置记录，仅用于调试与数据核对")
    @GetMapping("findAll")
    public List<HospitalSet> findAllHospitalSet() {
        //调用service的方法
        List<HospitalSet> list = hospitalSetService.list();
        return list;
    }

    //2 逻辑删除医院设置
    @ApiOperation(value = "删除医院设置", notes = "按主键逻辑删除，删除后该医院无法再通过签名校验调用平台接口")
    @DeleteMapping("{id}")
    public Result removeHospSet(@ApiParam(name = "id", value = "医院设置id", required = true)
                                @PathVariable Long id) {
        boolean flag = hospitalSetService.removeById(id);
        if (flag) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    //3 条件查询带分页
    @ApiOperation(value = "分页查询医院设置", notes = "支持按医院名称模糊匹配、医院编号精确匹配，两个条件可组合使用")
    @PostMapping("findPageHospSet/{current}/{limit}")
    public Result findPageHospSet(@ApiParam(name = "current", value = "当前页码，从 1 开始", required = true)
                                  @PathVariable long current,
                                  @ApiParam(name = "limit", value = "每页记录数", required = true)
                                  @PathVariable long limit,
                                  @RequestBody
                                          (required = false) HospitalSetQueryVo hospitalSetQueryVo) {
        //创建page对象，传递当前页，每页记录数
        Page<HospitalSet> page = new Page<>(current, limit);
        //构建条件
        QueryWrapper<HospitalSet> wrapper = new QueryWrapper<>();
        String hosname = hospitalSetQueryVo.getHosname();//医院名称
        String hoscode = hospitalSetQueryVo.getHoscode();//医院编号
        if (!StringUtils.isEmpty(hosname)) {
            wrapper.like("hosname", hospitalSetQueryVo.getHosname());
        }
        if (!StringUtils.isEmpty(hoscode)) {
            wrapper.eq("hoscode", hospitalSetQueryVo.getHoscode());
        }
        //调用方法实现分页查询
        Page<HospitalSet> pageHospitalSet = hospitalSetService.page(page, wrapper);
        //返回结果
        return Result.ok(pageHospitalSet);
    }

    //4 添加医院设置
    @ApiOperation(value = "新增医院设置", notes = "新增时自动生成 32 位 MD5 签名密钥 signKey，状态默认置为 1（启用）；signKey 需线下交付给医院用于验签")
    @PostMapping("saveHospitalSet")
    public Result saveHospitalSet(@ApiParam(name = "hospitalSet", value = "医院设置信息（医院编号、医院名称、联系人、接口地址等）", required = true)
                                  @RequestBody HospitalSet hospitalSet) {
        //设置状态 1 使用 0 不能使用
        hospitalSet.setStatus(1);
        //签名秘钥
        Random random = new Random();
        hospitalSet.setSignKey(MD5.encrypt(System.currentTimeMillis() + "" + random.nextInt(1000)));
        //调用service
        boolean save = hospitalSetService.save(hospitalSet);
        if (save) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    //5 根据id获取医院设置
    @ApiOperation(value = "查询医院设置详情", notes = "按主键查询单条医院设置，用于编辑回显")
    @GetMapping("getHospSet/{id}")
    public Result getHospSet(@ApiParam(name = "id", value = "医院设置id", required = true)
                             @PathVariable Long id) {
        HospitalSet hospitalSet = hospitalSetService.getById(id);
        return Result.ok(hospitalSet);
    }

    //6 修改医院设置
    @ApiOperation(value = "修改医院设置", notes = "按主键整体更新，未传字段会被置空，请先查询详情再提交完整对象")
    @PostMapping("updateHospitalSet")
    public Result updateHospitalSet(@ApiParam(name = "hospitalSet", value = "医院设置信息，需携带主键 id", required = true)
                                    @RequestBody HospitalSet hospitalSet) {
        boolean flag = hospitalSetService.updateById(hospitalSet);
        if (flag) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    //7 批量删除医院设置
    @ApiOperation(value = "批量删除医院设置", notes = "请求体传主键数组，一次删除多条记录")
    @DeleteMapping("batchRemove")
    public Result batchRemoveHospitalSet(@ApiParam(name = "idList", value = "医院设置id数组，如 [1,2,3]", required = true)
                                         @RequestBody List<Long> idList) {
        hospitalSetService.removeByIds(idList);
        return Result.ok();
    }

    //8 医院设置锁定和解锁
    @ApiOperation(value = "启用/停用医院设置", notes = "status 传 1 启用、传 0 停用；停用后该医院无法调用平台接口")
    @PutMapping("lockHospitalSet/{id}/{status}")
    public Result lockHospitalSet(@ApiParam(name = "id", value = "医院设置id", required = true)
                                  @PathVariable Long id,
                                  @ApiParam(name = "status", value = "状态（1：启用 0：停用）", required = true)
                                  @PathVariable Integer status) {
        //根据id查询医院设置信息
        HospitalSet hospitalSet = hospitalSetService.getById(id);
        //设置状态
        hospitalSet.setStatus(status);
        //调用方法
        hospitalSetService.updateById(hospitalSet);
        return Result.ok();
    }

    //9 发送签名秘钥
    @ApiOperation(value = "发送签名密钥", notes = "把医院编号与签名密钥通过短信下发给医院联系人；当前仅查询数据，短信发送尚未实现")
    @PutMapping("sendKey/{id}")
    public Result lockHospitalSet(@ApiParam(name = "id", value = "医院设置id", required = true)
                                  @PathVariable Long id) {
        HospitalSet hospitalSet = hospitalSetService.getById(id);
        String signKey = hospitalSet.getSignKey();
        String hoscode = hospitalSet.getHoscode();
        //TODO 发送短信后续完善 通过短信的形式发送医院编号与签名key给联系
        return Result.ok();
    }

}