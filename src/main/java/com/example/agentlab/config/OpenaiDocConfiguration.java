package com.example.agentlab.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc 接口文档配置。
 * <p>
 * 声明 Authorization 请求头安全方案，使 swagger-ui 页面出现 Authorize 按钮，
 * 调试接口时可以设置 TokenInterceptor 校验所需的 Authorization 请求头。
 */
@Configuration
public class OpenaiDocConfiguration {


    /**
     * 安全方案名称，对应 TokenInterceptor 读取的 Authorization 请求头。
     */
    private static final String SECURITY_SCHEME_NAME = "Authorization";

    /**
     * 构建 OpenAPI 文档模型，注册 Authorization 请求头安全方案并全局生效。
     *
     * @return OpenAPI 文档模型
     */
    @Bean
    public OpenAPI openApi() {
        SecurityScheme authorizationScheme = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name(SECURITY_SCHEME_NAME)
                .description("登录鉴权 Token，填写完整 Authorization 请求头值（支持 Bearer xxx 或裸 token）");
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, authorizationScheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }

}
