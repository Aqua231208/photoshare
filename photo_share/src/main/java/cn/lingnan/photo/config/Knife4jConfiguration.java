package cn.lingnan.photo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(
                new Info()
                        .title("图片交易平台API")
                        .version("1.0")
                        .description("图片交易平台接口文档"));
    }
    
    @Bean
    public GroupedOpenApi userAPI() {
        return GroupedOpenApi.builder()
                .group("用户相关接口")
                .pathsToMatch("/api/v1/user/**")
                .build();
    }

    @Bean
    public GroupedOpenApi hallAPI() {
        return GroupedOpenApi.builder()
                .group("分享大厅接口")
                .pathsToMatch("/api/v1/hall/**")
                .build();
    }

    @Bean
    public GroupedOpenApi albumAPI() {
        return GroupedOpenApi.builder()
                .group("相册相关接口")
                .pathsToMatch("/api/v1/album/**")
                .build();
    }

    @Bean
    public GroupedOpenApi imageAPI() {
        return GroupedOpenApi.builder()
                .group("图片相关接口")
                .pathsToMatch("/api/v1/image/**")
                .build();
    }

    @Bean
    public GroupedOpenApi orderAPI() {
        return GroupedOpenApi.builder()
                .group("订单相关接口")
                .pathsToMatch("/api/v1/order/**")
                .build();
    }

    @Bean
    public GroupedOpenApi collectAPI() {
        return GroupedOpenApi.builder()
                .group("收藏相关接口")
                .pathsToMatch("/api/v1/collect/**")
                .build();
    }

    @Bean
    public GroupedOpenApi browseAPI() {
        return GroupedOpenApi.builder()
                .group("浏览相关接口")
                .pathsToMatch("/api/v1/browse/**")
                .build();
    }

    @Bean
    public GroupedOpenApi commentAPI() {
        return GroupedOpenApi.builder()
                .group("评论相关接口")
                .pathsToMatch("/api/v1/comment/**")
                .build();
    }

    @Bean
    public GroupedOpenApi chatAPI() {
        return GroupedOpenApi.builder()
                .group("聊天相关接口")
                .pathsToMatch("/api/v1/chat/**")
                .build();
    }

    @Bean
    public GroupedOpenApi reportAPI() {
        return GroupedOpenApi.builder()
                .group("举报相关接口")
                .pathsToMatch("/api/v1/report/**")
                .build();
    }

    @Bean
    public GroupedOpenApi complaintAPI() {
        return GroupedOpenApi.builder()
                .group("投诉相关接口")
                .pathsToMatch("/api/v1/complaint/**")
                .build();
    }

    @Bean
    public GroupedOpenApi adminAPI() {
        return GroupedOpenApi.builder()
                .group("管理员接口")
                .pathsToMatch("/api/v1/admin/**")
                .build();
    }
}