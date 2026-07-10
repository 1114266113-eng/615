package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DriverTestController {
    
    @GetMapping("/test-driver")
    public String testDriver() {
        try {
            Class.forName("org.postgresql.Driver");
            return "✅ PostgreSQL 驱动加载成功！";
        } catch (ClassNotFoundException e) {
            return "❌ PostgreSQL 驱动加载失败：" + e.getMessage();
        }
    }
}