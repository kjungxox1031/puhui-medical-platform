package com.atguigu.yygh.common.config;

import com.google.common.base.Predicates;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Contact;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

/**
 * Swagger2配置信息
 */
@Configuration
@EnableSwagger2
public class Swagger2Config {

    @Bean
    public Docket webApiConfig(){

        return new Docket(DocumentationType.SWAGGER_2)
                .groupName("webApi")
                .apiInfo(webApiInfo())
                .select()
                //只显示api路径下的页面
                .paths(Predicates.and(PathSelectors.regex("/api/.*")))
                .build();

    }

    @Bean
    public Docket adminApiConfig(){

        return new Docket(DocumentationType.SWAGGER_2)
                .groupName("adminApi")
                .apiInfo(adminApiInfo())
                .select()
                //只显示admin路径下的页面
                .paths(Predicates.and(PathSelectors.regex("/admin/.*")))
                .build();

    }

    private ApiInfo webApiInfo(){

        return new ApiInfoBuilder()
                .title("预约挂号平台-用户端接口文档")
                .description("本文档描述患者端（公众号/小程序）使用的接口，包括登录认证、医院与科室查询、排班号源、预约下单、微信支付、就诊人与问诊服务")
                .version("1.0")
                .contact(new Contact("预约挂号平台-用户端技术组", "http://atguigu.com", "493211102@qq.com"))
                .build();
    }

    private ApiInfo adminApiInfo(){

        return new ApiInfoBuilder()
                .title("预约挂号平台-运营后台接口文档")
                .description("本文档描述运营管理后台使用的接口，包括医院与科室管理、医生与排班管理、预约订单、用户与实名认证审核、数据字典、公告与数据统计")
                .version("1.0")
                .contact(new Contact("预约挂号平台-运营后台技术组", "http://atguigu.com", "49321112@qq.com"))
                .build();
    }


}