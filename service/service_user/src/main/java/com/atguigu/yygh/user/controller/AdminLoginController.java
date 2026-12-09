package com.atguigu.yygh.user.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.JwtHelper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营管理后台登录接口
 */
@Api(tags = "运营后台-登录认证", description = "运营后台登录认证：账号登录、获取当前登录用户信息与退出登录")
@RestController
@RequestMapping("/api/user/admin")
public class AdminLoginController {

    private static final String DEFAULT_AVATAR = "https://cdn.xiongsihao.com/footer_image.jpeg";
    private static final Integer CODE_TOKEN_INVALID = 50014;

    /**
     * 后台账号配置，格式为 用户名:密码，多个账号用英文逗号分隔
     */
    @Value("${admin.login.accounts:admin:admin,editor:editor}")
    private String accounts;

    /**
     * 登录：校验账号密码，成功后签发 JWT
     */
    @ApiOperation(value = "后台账号登录", notes = "请求体传 username 与 password，账号列表由配置 admin.login.accounts 维护（格式 用户名:密码，逗号分隔）；" +
            "成功后返回 token，后续后台接口需在请求头携带该 token")
    @PostMapping("login")
    public Result login(@ApiParam(name = "loginBody", value = "登录参数：username（账号）、password（密码）", required = true)
                        @RequestBody Map<String, String> loginBody) {
        String username = loginBody == null ? null : loginBody.get("username");
        String password = loginBody == null ? null : loginBody.get("password");

        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password)) {
            return Result.fail().message("用户名和密码不能为空");
        }

        username = username.trim();
        String expectPassword = parseAccounts().get(username);
        if (expectPassword == null) {
            return Result.fail().message("用户名或密码不正确");
        }
        if (!expectPassword.equals(password)) {
            return Result.fail().message("用户名或密码不正确");
        }

        Long userId = adminUserId(username);
        String token = JwtHelper.createToken(userId, username);

        Map<String, Object> data = new HashMap<>(2);
        data.put("token", token);
        return Result.ok(data);
    }

    /**
     * 获取登录用户信息：校验 token 有效性后返回角色、姓名、头像
     */
    @ApiOperation(value = "查询登录用户信息", notes = "token 可放在请求头或 query 参数中；token 为空/失效/账号已不存在时返回 50014，前端据此跳转登录页")
    @GetMapping("info")
    public Result info(@ApiParam(name = "token", value = "登录令牌，不传则读取请求头 token", required = false)
                       @RequestParam(required = false) String token, HttpServletRequest request) {
        String realToken = StringUtils.isEmpty(token) ? request.getHeader("token") : token;
        if (StringUtils.isEmpty(realToken)) {
            return Result.fail().code(CODE_TOKEN_INVALID).message("token为空，请重新登录");
        }

        String userName;
        try {
            userName = JwtHelper.getUserName(realToken);
        } catch (Exception e) {
            return Result.fail().code(CODE_TOKEN_INVALID).message("token已失效，请重新登录");
        }
        if (StringUtils.isEmpty(userName)) {
            return Result.fail().code(CODE_TOKEN_INVALID).message("token已失效，请重新登录");
        }
        if (parseAccounts().get(userName) == null) {
            return Result.fail().code(CODE_TOKEN_INVALID).message("账号不存在，请重新登录");
        }

        List<String> roles = new ArrayList<>(1);
        roles.add("admin");

        Map<String, Object> data = new HashMap<>(4);
        data.put("name", userName);
        data.put("avatar", DEFAULT_AVATAR);
        data.put("roles", roles);
        return Result.ok(data);
    }

    /**
     * 退出登录：JWT 无状态，前端清除本地 token 即可
     */
    @ApiOperation(value = "退出登录", notes = "JWT 为无状态令牌，服务端不做注销处理，前端清除本地 token 即可；接口仅返回成功响应")
    @PostMapping("logout")
    public Result logout() {
        return Result.ok();
    }

    /**
     * 解析配置中的账号列表
     */
    private Map<String, String> parseAccounts() {
        Map<String, String> accountMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(accounts)) {
            return accountMap;
        }
        for (String item : accounts.split(",")) {
            String[] pair = item.split(":");
            if (pair.length == 2 && !StringUtils.isEmpty(pair[0].trim())) {
                accountMap.put(pair[0].trim(), pair[1].trim());
            }
        }
        return accountMap;
    }

    /**
     * 由用户名生成稳定的用户id，供 JWT 使用
     */
    private Long adminUserId(String userName) {
        int index = 0;
        for (Map.Entry<String, String> entry : parseAccounts().entrySet()) {
            if (entry.getKey().equals(userName)) {
                break;
            }
            index++;
        }
        return (long) (index + 1);
    }
}