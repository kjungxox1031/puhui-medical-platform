package com.atguigu.yygh.controller;

import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 网关接口文档导航
 *
 * 网关本身是 WebFlux 应用，不包含任何业务接口，也没有配置 Swagger 路由，
 * 因此访问 http://localhost:8080/swagger-ui.html 只会拿到 springfox 的静态空页面，
 * 由于 /v2/api-docs 不存在，页面会一直转圈。
 * 这里用一个真正的导航页替代该残留页面，并让 /v2/api-docs 返回服务清单，避免 404。
 */
@RestController
public class SwaggerIndexController {

    private static final String[][] SERVICES = {
            {"service-user", "8150", "用户、就诊人、微信登录、实名认证", "webApi / adminApi"},
            {"service-hosp", "8201", "医院、科室、医生、排班、在线问诊、小程序业务", "webApi / adminApi"},
            {"service-cmn", "8202", "数据字典、公告", "webApi / adminApi"},
            {"service-msm", "8204", "短信验证码", "webApi / adminApi"},
            {"service-oss", "8205", "文件上传（阿里云 OSS）", "webApi / adminApi"},
            {"service-order", "8206", "预约订单、微信支付、退款", "webApi / adminApi"},
            {"service-task", "8207", "定时任务（就诊提醒）", "webApi / adminApi"},
            {"service-statistics", "8208", "预约统计", "webApi / adminApi"},
            {"hospital-side", "9998", "医院端后台（模拟医院 HIS，含平台接口与订单回调）", "webApi（单分组）"}
    };

    private static final Pattern SAFE_HOST = Pattern.compile("^[A-Za-z0-9._:\\[\\]-]+$");

    @GetMapping(value = "/swagger-ui.html", produces = MediaType.TEXT_HTML_VALUE)
    public String swaggerIndex(ServerWebExchange exchange) {
        String base = baseUrl(exchange.getRequest());
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n<html lang='zh-CN'>\n<head>\n<meta charset='UTF-8'>\n");
        sb.append("<title>预约挂号平台 · 接口文档导航</title>\n");
        sb.append("<style>\n");
        sb.append("body{font-family:'Microsoft YaHei',Arial,sans-serif;margin:0;padding:32px;background:#f5f7fa;color:#1f2d3d;}\n");
        sb.append(".wrap{max-width:1080px;margin:0 auto;background:#fff;border-radius:8px;padding:28px 32px;box-shadow:0 2px 12px rgba(0,0,0,.06);}\n");
        sb.append("h1{font-size:22px;margin:0 0 8px;}\n");
        sb.append(".tip{background:#fff8e6;border-left:4px solid #e6a23c;padding:12px 16px;border-radius:4px;color:#8a6d3b;line-height:1.7;margin:18px 0;}\n");
        sb.append("table{width:100%;border-collapse:collapse;margin-top:12px;font-size:14px;}\n");
        sb.append("th,td{border:1px solid #ebeef5;padding:10px 12px;text-align:left;}\n");
        sb.append("th{background:#fafafa;font-weight:600;}\n");
        sb.append("a{color:#409eff;text-decoration:none;}a:hover{text-decoration:underline;}\n");
        sb.append(".muted{color:#909399;font-size:13px;}\n");
        sb.append("</style>\n</head>\n<body>\n<div class='wrap'>\n");
        sb.append("<h1>预约挂号平台 · 接口文档导航</h1>\n");
        sb.append("<p class='muted'>网关 8080 只做路由转发与鉴权，不代理 Swagger 文档；接口文档请直接访问下方各服务的端口。</p>\n");
        sb.append("<p class='muted'>本页链接按当前访问地址自动生成，当前站点：<code>").append(base).append("</code>（用局域网 IP 或穿透域名打开时，链接会自动跟着变）。</p>\n");
        sb.append("<div class='tip'>");
        sb.append("<b>使用说明：</b><br>");
        sb.append("1. 点击「打开文档」进入对应服务的 Swagger UI，在右上角下拉框切换 <b>webApi</b>（用户端 / 小程序）与 <b>adminApi</b>（运营后台）分组；<br>");
        sb.append("2. 需要导入 Postman / Apifox 时，使用「JSON 描述」列的地址；<br>");
        sb.append("3. 访问不到请先确认容器已启动：<code>docker ps | findstr puhui</code>。");
        sb.append("</div>\n");
        sb.append("<table>\n<tr><th>服务</th><th>端口</th><th>职责</th><th>分组</th><th>Swagger UI</th><th>JSON 描述（需带 group 参数）</th></tr>\n");
        for (String[] service : SERVICES) {
            sb.append("<tr>");
            sb.append("<td>").append(service[0]).append("</td>");
            sb.append("<td>").append(service[1]).append("</td>");
            sb.append("<td>").append(service[2]).append("</td>");
            sb.append("<td>").append(service[3]).append("</td>");
            sb.append("<td><a href='").append(base).append(":").append(service[1]).append("/swagger-ui.html' target='_blank'>打开文档</a></td>");
            sb.append("<td><a href='").append(base).append(":").append(service[1]).append("/v2/api-docs?group=webApi' target='_blank'>webApi</a>");
            if (!service[3].startsWith("webApi（单分组）")) {
                sb.append(" | <a href='").append(base).append(":").append(service[1]).append("/v2/api-docs?group=adminApi' target='_blank'>adminApi</a>");
            }
            sb.append("</td>");
            sb.append("</tr>\n");
        }
        sb.append("</table>\n");
        sb.append("<p class='muted' style='margin-top:18px;'>注意：springfox 的 <code>/v2/api-docs</code> 必须带 <code>?group=webApi</code> 或 <code>?group=adminApi</code>，不带 group 会返回 404。</p>\n");
        sb.append("<p class='muted' style='margin-top:18px;'>医院 HIS 对接（签名算法、平台接口、医院接口）见项目文档：<code>docs/医院对接接口规范.md</code></p>\n");
        sb.append("</div>\n</body>\n</html>\n");
        return sb.toString();
    }

    @GetMapping(value = "/v2/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> apiDocs(ServerWebExchange exchange) {
        String base = baseUrl(exchange.getRequest());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("note", "网关不代理 Swagger 文档，请直接访问各服务端口；本地址返回的是文档索引而非 OpenAPI 描述文件");
        result.put("gateway", base);
        List<Map<String, Object>> services = new ArrayList<>();
        for (String[] service : SERVICES) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("service", service[0]);
            item.put("port", Integer.valueOf(service[1]));
            item.put("description", service[2]);
            item.put("groups", service[3]);
            item.put("ui", base + ":" + service[1] + "/swagger-ui.html");
            item.put("docsWebApi", base + ":" + service[1] + "/v2/api-docs?group=webApi");
            item.put("docsAdminApi", service[3].startsWith("webApi（单分组）")
                    ? null
                    : base + ":" + service[1] + "/v2/api-docs?group=adminApi");
            services.add(item);
        }
        result.put("services", services);
        return result;
    }

    /**
     * 按当前请求解析站点前缀，例如 http://192.168.1.23 或 https://demo.example.com。
     * 优先取反向代理写入的 X-Forwarded-Host / X-Forwarded-Proto，其次取 Host 头；
     * 解析结果做白名单校验，非法时回退 http://localhost，避免 Host 头注入。
     */
    private static String baseUrl(ServerHttpRequest request) {
        String proto = "http";
        String forwardedProto = request.getHeaders().getFirst("X-Forwarded-Proto");
        if (forwardedProto != null) {
            String candidate = forwardedProto.split(",")[0].trim().toLowerCase();
            if ("http".equals(candidate) || "https".equals(candidate)) {
                proto = candidate;
            }
        }
        String host = request.getHeaders().getFirst("X-Forwarded-Host");
        if (host == null || host.trim().isEmpty()) {
            host = request.getHeaders().getFirst("Host");
        }
        if (host == null) {
            return proto + "://localhost";
        }
        host = host.split(",")[0].trim();
        String hostname = host;
        if (hostname.startsWith("[")) {
            int end = hostname.indexOf(']');
            if (end > 0) {
                hostname = hostname.substring(0, end + 1);
            }
        } else {
            int colon = hostname.indexOf(':');
            if (colon > 0) {
                hostname = hostname.substring(0, colon);
            }
        }
        if (!SAFE_HOST.matcher(hostname).matches()) {
            return proto + "://localhost";
        }
        return proto + "://" + hostname;
    }
}