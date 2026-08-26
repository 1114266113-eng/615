package com.sunsheen.hearken.Sunsheen_system;

//import com.sunsheen.jfids.das.spring.registry.client.annotation.EnableRegistryClient;
import java.util.concurrent.Executor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.annotation.EnableTransactionManagement;



//执行包就放开，依赖包就注释
@SpringBootApplication(scanBasePackages = {"com.sunsheen"})
@EnableTransactionManagement//开始注解版事务
@EnableAsync
@EnableScheduling
public class Sunsheen_systemApplication {

    public static void main(String[] args) { 
        SpringApplication.run(Sunsheen_systemApplication.class, args);
    }

    @Bean("taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("task-executor-");
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

}
