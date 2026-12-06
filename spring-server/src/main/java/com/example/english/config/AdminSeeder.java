package com.example.english.config;

import com.example.english.entity.Admin;
import com.example.english.mapper.AdminMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 首次启动时创建默认管理员。
 * 不在 SQL 里写死 BCrypt 哈希：哈希算法/强度一旦调整，写死的那份就没法验证了，
 * 而且明文密码出现在 SQL 文件里也不好。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final AdminMapper adminMapper;

    @Value("${app.admin.username:admin}")
    private String username;

    @Value("${app.admin.password:Admin@2026}")
    private String password;

    @Override
    public void run(String... args) {
        Long count = adminMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        Admin admin = new Admin();
        admin.setUsername(username);
        admin.setPassword(new BCryptPasswordEncoder().encode(password));
        admin.setName("管理员");
        admin.setCreatedAt(LocalDateTime.now());
        adminMapper.insert(admin);
        log.info("已创建默认管理员：{}（请尽快修改密码）", username);
    }
}
