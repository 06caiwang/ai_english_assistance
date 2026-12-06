package com.example.english.dto;

import java.util.List;

/** 管理端专用 DTO，和用户端 Dtos 分开，避免两边字段互相污染。 */
public class AdminDtos {

    public record AdminLoginReq(String username, String password) {
    }

    public record AdminLoginResp(String token, String name, String username) {
    }

    public record StatsResp(
            long userTotal,
            long userToday,
            long activeToday,
            long answersToday,
            long translateTotal,
            long essayTotal,
            long generateTotal,
            List<TrendItem> trend
    ) {
    }

    public record TrendItem(String date, long count) {
    }

    public record UserRow(
            Long id,
            String username,
            String nickname,
            int coin,
            int status,
            int level,
            int hunger,
            int learned,
            int accuracy,
            int streak,
            String createdAt
    ) {
    }

    public record UserPage(long total, int page, int size, List<UserRow> items) {
    }

    public record UserDetail(
            Long id,
            String username,
            String nickname,
            int coin,
            int status,
            String createdAt,
            String petName,
            int level,
            int exp,
            int hunger,
            String characterName,
            int learned,
            int accuracy,
            int streak,
            List<RecordRow> recentRecords
    ) {
    }

    public record RecordRow(String type, String title, String summary, String createdAt) {
    }

    public record CoinReq(Integer delta) {
    }

    public record PasswordReq(String password) {
    }

    public record StatusReq(Integer status) {
    }

    public record ChangePwdReq(String oldPassword, String newPassword) {
    }
}
