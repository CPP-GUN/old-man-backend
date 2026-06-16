package com.wolf.ai_talk_with_children;

import dev.langchain4j.community.store.embedding.redis.spring.RedisEmbeddingStoreAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAspectJAutoProxy(exposeProxy = true)//解释一下 exposeProxy = true 的作用:通过 Spring AOP 提供对当前代理对象的访问，使得可以在业务逻辑中访问到当前的代理对象。你可以在方法执行时通过 Aopcontext.currentProxy()获取当前的代理对象。
//@SpringBootApplication
@SpringBootApplication(exclude = {RedisEmbeddingStoreAutoConfiguration.class})//在启动类中排除 embedding 的自动装配，因为本项目用不到,不加报错
//@MapperScan("com.wolf.myaicodemother.mapper")
@EnableCaching
@EnableScheduling
public class AiTalkWithChildrenApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiTalkWithChildrenApplication.class, args);
    }

}
