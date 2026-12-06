package com.example.english.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.english.common.BizException;
import com.example.english.dto.AdminDtos;
import com.example.english.dto.Dtos;
import com.example.english.entity.Admin;
import com.example.english.entity.CharacterEntity;
import com.example.english.entity.Essay;
import com.example.english.entity.EssayGenerate;
import com.example.english.entity.Pet;
import com.example.english.entity.TranslateRecord;
import com.example.english.entity.User;
import com.example.english.mapper.AdminMapper;
import com.example.english.mapper.AdminQueryMapper;
import com.example.english.mapper.CharacterMapper;
import com.example.english.mapper.EssayGenerateMapper;
import com.example.english.mapper.EssayMapper;
import com.example.english.mapper.PetMapper;
import com.example.english.mapper.TranslateRecordMapper;
import com.example.english.mapper.UserCharacterMapper;
import com.example.english.mapper.UserFoodMapper;
import com.example.english.mapper.UserMapper;
import com.example.english.mapper.UserWordMapper;
import com.example.english.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int MAX_SIZE = 50;

    private final AdminMapper adminMapper;
    private final AdminQueryMapper query;
    private final UserMapper userMapper;
    private final PetMapper petMapper;
    private final CharacterMapper characterMapper;
    private final UserWordMapper userWordMapper;
    private final UserFoodMapper userFoodMapper;
    private final UserCharacterMapper userCharacterMapper;
    private final TranslateRecordMapper translateMapper;
    private final EssayMapper essayMapper;
    private final EssayGenerateMapper generateMapper;
    private final StatsService statsService;
    private final JwtUtil jwtUtil;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // ---------------- 登录 ----------------

    public AdminDtos.AdminLoginResp login(AdminDtos.AdminLoginReq req) {
        Admin admin = adminMapper.selectOne(
                Wrappers.<Admin>lambdaQuery().eq(Admin::getUsername, req.username()));
        if (admin == null || !encoder.matches(req.password(), admin.getPassword())) {
            throw new BizException("管理员账号或密码错误");
        }
        log.info("[admin] login: {}", admin.getUsername());
        return new AdminDtos.AdminLoginResp(
                jwtUtil.issue(admin.getId(), JwtUtil.ROLE_ADMIN),
                admin.getName() == null ? admin.getUsername() : admin.getName(),
                admin.getUsername());
    }

    /** 管理员改自己的密码 */
    public void changePassword(Long adminId, String oldPassword, String newPassword) {
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw new BizException(401, "管理员不存在");
        }
        if (!encoder.matches(oldPassword == null ? "" : oldPassword, admin.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        admin.setPassword(encoder.encode(newPassword));
        adminMapper.updateById(admin);
        log.info("[admin] {} 修改了自己的密码", admin.getUsername());
    }

    // ---------------- 概览 ----------------

    public AdminDtos.StatsResp stats() {
        List<AdminDtos.TrendItem> trend = new ArrayList<>();
        for (Map<String, Object> row : query.newUserTrend()) {
            trend.add(new AdminDtos.TrendItem(
                    String.valueOf(row.get("d")),
                    ((Number) row.get("c")).longValue()));
        }
        return new AdminDtos.StatsResp(
                query.userTotal(), query.userToday(), query.activeToday(), query.answersToday(),
                query.translateTotal(), query.essayTotal(), query.generateTotal(), trend);
    }

    // ---------------- 账号 ----------------

    public AdminDtos.UserPage users(String keyword, int page, int size) {
        int p = Math.max(1, page);
        int s = size <= 0 ? 10 : Math.min(size, MAX_SIZE);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        var wrapper = Wrappers.<User>lambdaQuery().orderByDesc(User::getId);
        if (kw != null) {
            wrapper.and(w -> w.like(User::getUsername, kw).or().like(User::getNickname, kw));
        }
        long total = userMapper.selectCount(wrapper);
        wrapper.last("LIMIT " + s + " OFFSET " + (p - 1) * s);

        List<AdminDtos.UserRow> items = new ArrayList<>();
        for (User u : userMapper.selectList(wrapper)) {
            items.add(toRow(u));
        }
        return new AdminDtos.UserPage(total, p, s, items);
    }

    public AdminDtos.UserDetail detail(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException("用户不存在");
        }
        Pet pet = petMapper.selectOne(Wrappers.<Pet>lambdaQuery().eq(Pet::getUserId, userId));
        Dtos.StatsResp st = statsService.stats(userId);

        String charName = "";
        if (pet != null && pet.getCharacterId() != null) {
            CharacterEntity c = characterMapper.selectById(pet.getCharacterId());
            charName = c == null ? "" : c.getName();
        }

        return new AdminDtos.UserDetail(
                u.getId(), u.getUsername(), u.getNickname(), coin(u), status(u), fmt(u.getCreatedAt()),
                pet == null ? "" : pet.getName(),
                pet == null ? 0 : pet.getLevel(),
                pet == null ? 0 : pet.getExp(),
                pet == null ? 0 : pet.getHunger(),
                charName,
                st.learnedCount(),
                Math.round((float) (st.accuracy() * 100)),
                st.streakDays(),
                recentRecords(userId));
    }

    public int addCoin(Long userId, Integer delta) {
        if (delta == null || delta == 0) {
            throw new BizException("请填写要调整的金币数");
        }
        User u = requireUser(userId);
        int next = Math.max(0, Math.min(99999, coin(u) + delta));
        u.setCoin(next);
        userMapper.updateById(u);
        log.info("[admin] coin user={} delta={} -> {}", userId, delta, next);
        return next;
    }

    public void resetPassword(Long userId, String password) {
        if (password == null || password.length() < 6) {
            throw new BizException("密码至少 6 位");
        }
        User u = requireUser(userId);
        u.setPassword(encoder.encode(password));
        userMapper.updateById(u);
        log.info("[admin] reset password user={}", userId);
    }

    public void setStatus(Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态只能是 0 或 1");
        }
        User u = requireUser(userId);
        u.setStatus(status);
        userMapper.updateById(u);
        log.info("[admin] status user={} -> {}", userId, status);
    }

    /** 重置学习进度：清空学习记录，宠物回到初始状态 */
    @Transactional
    public void resetProgress(Long userId) {
        requireUser(userId);
        userWordMapper.delete(Wrappers.<com.example.english.entity.UserWord>lambdaQuery()
                .eq(com.example.english.entity.UserWord::getUserId, userId));
        Pet pet = petMapper.selectOne(Wrappers.<Pet>lambdaQuery().eq(Pet::getUserId, userId));
        if (pet != null) {
            pet.setLevel(1);
            pet.setExp(0);
            pet.setHunger(100);
            pet.setLastFedAt(LocalDateTime.now());
            petMapper.updateById(pet);
        }
        log.info("[admin] reset progress user={}", userId);
    }

    /** 删除账号：先清关联数据，再删主表，否则会留下孤儿记录 */
    @Transactional
    public void deleteUser(Long userId) {
        User u = requireUser(userId);
        translateMapper.delete(Wrappers.<TranslateRecord>lambdaQuery()
                .eq(TranslateRecord::getUserId, userId));
        essayMapper.delete(Wrappers.<Essay>lambdaQuery().eq(Essay::getUserId, userId));
        generateMapper.delete(Wrappers.<EssayGenerate>lambdaQuery()
                .eq(EssayGenerate::getUserId, userId));
        userWordMapper.delete(Wrappers.<com.example.english.entity.UserWord>lambdaQuery()
                .eq(com.example.english.entity.UserWord::getUserId, userId));
        userFoodMapper.delete(Wrappers.<com.example.english.entity.UserFood>lambdaQuery()
                .eq(com.example.english.entity.UserFood::getUserId, userId));
        userCharacterMapper.delete(Wrappers.<com.example.english.entity.UserCharacter>lambdaQuery()
                .eq(com.example.english.entity.UserCharacter::getUserId, userId));
        petMapper.delete(Wrappers.<Pet>lambdaQuery().eq(Pet::getUserId, userId));
        userMapper.deleteById(userId);
        log.warn("[admin] delete user={} ({})", userId, u.getUsername());
    }

    // ---------------- 记录 ----------------

    public Map<String, Object> records(String type, String keyword, int page, int size) {
        int p = Math.max(1, page);
        int s = size <= 0 ? 10 : Math.min(size, MAX_SIZE);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        int offset = (p - 1) * s;

        List<AdminDtos.RecordRow> items = new ArrayList<>();
        long total;
        switch (type) {
            case "essay" -> {
                total = query.essayCount(kw);
                for (Essay e : query.essayPage(kw, s, offset)) {
                    String content = e.getContent() == null ? "" : e.getContent().replace("\n", " ");
                    items.add(new AdminDtos.RecordRow("essay",
                            "作文打分 " + (e.getScore() == null ? "-" : e.getScore()) + " 分",
                            cut(content, 80), fmt(e.getCreatedAt())));
                }
            }
            case "generate" -> {
                total = query.generateCount(kw);
                for (EssayGenerate g : query.generatePage(kw, s, offset)) {
                    items.add(new AdminDtos.RecordRow("generate",
                            g.getTopic(),
                            (g.getWordCount() == null ? 0 : g.getWordCount()) + " 词 · "
                                    + cut(g.getEssay(), 60), fmt(g.getCreatedAt())));
                }
            }
            default -> {
                total = query.translateCount(kw);
                for (TranslateRecord t : query.translatePage(kw, s, offset)) {
                    items.add(new AdminDtos.RecordRow("translate", t.getText(),
                            cut(t.getMeaning(), 80), fmt(t.getCreatedAt())));
                }
            }
        }
        return Map.of("total", total, "page", p, "size", s, "items", items);
    }

    private List<AdminDtos.RecordRow> recentRecords(Long userId) {
        List<AdminDtos.RecordRow> rows = new ArrayList<>();
        translateMapper.selectPage(userId, 3, 0).forEach(t -> rows.add(
                new AdminDtos.RecordRow("translate", t.getText(), cut(t.getMeaning(), 50), fmt(t.getCreatedAt()))));
        essayMapper.selectPage(userId, 2, 0).forEach(e -> rows.add(
                new AdminDtos.RecordRow("essay", "打分 " + e.getScore(), cut(e.getContent(), 50), fmt(e.getCreatedAt()))));
        generateMapper.selectPage(userId, 2, 0).forEach(g -> rows.add(
                new AdminDtos.RecordRow("generate", g.getTopic(), cut(g.getEssay(), 50), fmt(g.getCreatedAt()))));
        rows.sort((a, b) -> b.createdAt().compareTo(a.createdAt()));
        return rows.size() > 5 ? rows.subList(0, 5) : rows;
    }

    // ---------------- 工具 ----------------

    private AdminDtos.UserRow toRow(User u) {
        Pet pet = petMapper.selectOne(Wrappers.<Pet>lambdaQuery().eq(Pet::getUserId, u.getId()));
        Dtos.StatsResp st = statsService.stats(u.getId());
        return new AdminDtos.UserRow(
                u.getId(), u.getUsername(), u.getNickname(), coin(u), status(u),
                pet == null ? 0 : pet.getLevel(),
                pet == null ? 0 : pet.getHunger(),
                st.learnedCount(),
                Math.round((float) (st.accuracy() * 100)),
                st.streakDays(),
                fmt(u.getCreatedAt()));
    }

    private User requireUser(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException("用户不存在");
        }
        return u;
    }

    private int coin(User u) {
        return u.getCoin() == null ? 0 : u.getCoin();
    }

    private int status(User u) {
        return u.getStatus() == null ? 1 : u.getStatus();
    }

    private String fmt(LocalDateTime t) {
        return t == null ? "" : t.format(FMT);
    }

    private String cut(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
