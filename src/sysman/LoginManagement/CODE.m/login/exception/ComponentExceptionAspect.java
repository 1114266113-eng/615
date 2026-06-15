package com.sunsheen.hearken.Sunsheen_system.login.exception;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

import com.sunsheen.hearken.Sunsheen_system.login.common.util.InsertLogUtil;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import cn.dev33.satoken.stp.StpUtil;

@Aspect
@Component
@Slf4j
public class ComponentExceptionAspect {
    
    @Autowired
    private InsertLogUtil insertLogUtil;
    
    @Autowired
    private UserService userService;
    
   
    @Pointcut("execution(* com.sunsheen.jfids.system.bizass.core.ABaseComponent+.*(..))")
    public void allBaseComponentMethods() {}
    

    @Pointcut("execution(* com.sunsheen.jfids.system.bizass.core.ABaseComponent+.run(..))")
    public void baseComponentRunMethod() {}
    
    @AfterThrowing(pointcut = "baseComponentRunMethod()", throwing = "e")
    public void handleComponentException(JoinPoint joinPoint, Exception e) {
        try {
            log.error("Component执行异常: {}.{}", 
                joinPoint.getTarget().getClass().getName(), 
                joinPoint.getSignature().getName(), 
                e);
            
            // 记录日志
            try {
                String userId = StpUtil.getLoginIdAsString();
                User user = userService.getById(userId);
                if (user != null) {
                    insertLogUtil.saveLoginLog(
                        insertLogUtil.buildLoginLogParams(user.getAccount(), 2), 
                        "系统异常:" + e.getMessage()
                    );
                }
            } catch (Exception ex) {
                log.error("获取用户信息失败", ex);
            }
            
        } catch (Exception ex) {
            log.error("处理Component异常失败", ex);
        }
    }
}