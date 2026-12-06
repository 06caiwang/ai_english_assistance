package com.example.english.controller;

import com.example.english.common.Result;
import com.example.english.dto.AdminDtos;
import com.example.english.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @PostMapping("/auth/login")
    public Result<AdminDtos.AdminLoginResp> login(@RequestBody AdminDtos.AdminLoginReq req) {
        return Result.ok(adminService.login(req));
    }

    @PostMapping("/password")
    public Result<Void> changePassword(jakarta.servlet.http.HttpServletRequest request,
                                       @RequestBody AdminDtos.ChangePwdReq req) {
        Long adminId = (Long) request.getAttribute("adminId");
        adminService.changePassword(adminId, req.oldPassword(), req.newPassword());
        return Result.ok(null);
    }

    @GetMapping("/stats")
    public Result<AdminDtos.StatsResp> stats() {
        return Result.ok(adminService.stats());
    }

    @GetMapping("/users")
    public Result<AdminDtos.UserPage> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminService.users(keyword, page, size));
    }

    @GetMapping("/users/{id}")
    public Result<AdminDtos.UserDetail> detail(@PathVariable Long id) {
        return Result.ok(adminService.detail(id));
    }

    @PostMapping("/users/{id}/coin")
    public Result<Map<String, Object>> coin(@PathVariable Long id,
                                            @RequestBody AdminDtos.CoinReq req) {
        return Result.ok(Map.of("coin", adminService.addCoin(id, req.delta())));
    }

    @PostMapping("/users/{id}/password")
    public Result<Void> password(@PathVariable Long id,
                                 @RequestBody AdminDtos.PasswordReq req) {
        adminService.resetPassword(id, req.password());
        return Result.ok(null);
    }

    @PostMapping("/users/{id}/status")
    public Result<Void> status(@PathVariable Long id,
                               @RequestBody AdminDtos.StatusReq req) {
        adminService.setStatus(id, req.status());
        return Result.ok(null);
    }

    @PostMapping("/users/{id}/reset")
    public Result<Void> reset(@PathVariable Long id) {
        adminService.resetProgress(id);
        return Result.ok(null);
    }

    @DeleteMapping("/users/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteUser(id);
        return Result.ok(null);
    }

    @GetMapping("/records/{type}")
    public Result<Map<String, Object>> records(
            @PathVariable String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminService.records(type, keyword, page, size));
    }
}
