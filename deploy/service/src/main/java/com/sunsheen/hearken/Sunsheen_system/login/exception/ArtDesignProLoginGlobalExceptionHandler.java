/*
 * Proprietary Software License
 *
 * Copyright (c) 2025 iboot
 *
 * This software and its associated documentation ("Software") are proprietary property of iboot.
 * Without explicit written permission from iboot, no individual or entity may:
 *
 * 1. Copy, modify, merge, publish, distribute, sublicense, or sell copies of the Software;
 * 2. Reverse engineer, decompile, or disassemble the Software;
 * 3. Remove or alter any copyright notices or other proprietary markings in the Software;
 * 4. Use the Software for any commercial purposes.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL
 * IBOOT BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 * The Software may not be used without explicit written permission from iboot.
 * Author: tangsc.
 */

package com.sunsheen.hearken.Sunsheen_system.login.exception;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.sunsheen.hearken.Sunsheen_system.login.common.util.InsertLogUtil;
import com.sunsheen.hearken.Sunsheen_system.login.controller.AuthController;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;

import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;

/** 全局异常处理器 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {AuthController.class})
public class ArtDesignProLoginGlobalExceptionHandler {
    

 @Autowired
  private  InsertLogUtil insertLogUtil ;

  @Autowired
    private UserService userService;

  /** 处理其他所有异常 
   * @throws Exception */
  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.OK)
  public Object handleException(Exception e) throws Exception  {
    String userId = StpUtil.getLoginIdAsString();
    User user = userService.getById(userId);
    log.error("系统异常", e);
    //添加到日志记录
    insertLogUtil.saveLoginLog(insertLogUtil.buildLoginLogParams(user.getAccount(), 2), "系统异常:"+e.getMessage());
   return e.getMessage();
  }
}
