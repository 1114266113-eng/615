package com.sunsheen.hearken.Sunsheen_system.login.satoekn;

import org.springframework.context.annotation.Configuration;

import com.sunsheen.hearken.Sunsheen_system.login.common.util.IdUtil;

import cn.dev33.satoken.strategy.SaStrategy;
import jakarta.annotation.PostConstruct;

/** Sa-Token 的 token 生成策略,如需重写请在此类中配置打开注解 */
@Configuration
public class SaTokenConfigure {
  @PostConstruct
  public void rewriteSaStrategy() {
    SaStrategy.instance.createToken = (loginId, loginType) -> IdUtil.getMonotonicUlid();
  }
}
