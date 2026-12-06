package com.example.english.mapper;

import com.example.english.entity.Essay;
import com.example.english.entity.EssayGenerate;
import com.example.english.entity.TranslateRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 管理端专用查询。
 * 都是跨用户的聚合/筛选，放在单独 Mapper 里，不和用户端查询混在一起。
 */
public interface AdminQueryMapper {

    @Select("SELECT COUNT(*) FROM `user`")
    long userTotal();

    @Select("SELECT COUNT(*) FROM `user` WHERE created_at >= CURDATE()")
    long userToday();

    @Select("SELECT COUNT(*) FROM `user_word` WHERE updated_at >= CURDATE()")
    long answersToday();

    @Select("SELECT COUNT(*) FROM `translate_record`")
    long translateTotal();

    @Select("SELECT COUNT(*) FROM `essay`")
    long essayTotal();

    @Select("SELECT COUNT(*) FROM `essay_generate`")
    long generateTotal();

    /** 今日活跃：四张表任一在今天有记录的去重用户数 */
    @Select("""
            SELECT COUNT(DISTINCT uid) FROM (
                SELECT user_id uid FROM translate_record WHERE created_at >= CURDATE()
                UNION SELECT user_id FROM essay WHERE created_at >= CURDATE()
                UNION SELECT user_id FROM essay_generate WHERE created_at >= CURDATE()
                UNION SELECT user_id FROM user_word WHERE updated_at >= CURDATE()
            ) t
            """)
    long activeToday();

    /** 近 7 天新增用户，按天分组 */
    @Select("""
            SELECT DATE_FORMAT(created_at, '%m-%d') AS d, COUNT(*) AS c
            FROM `user`
            WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            GROUP BY DATE_FORMAT(created_at, '%m-%d')
            ORDER BY MIN(created_at)
            """)
    List<Map<String, Object>> newUserTrend();

    // ---------- 记录分页（可按用户名模糊筛选）----------

    @Select("""
            SELECT t.* FROM `translate_record` t JOIN `user` u ON u.id = t.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            ORDER BY t.created_at DESC, t.id DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<TranslateRecord> translatePage(@Param("kw") String keyword,
                                        @Param("size") int size,
                                        @Param("offset") int offset);

    @Select("""
            SELECT COUNT(*) FROM `translate_record` t JOIN `user` u ON u.id = t.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            """)
    long translateCount(@Param("kw") String keyword);

    @Select("""
            SELECT e.* FROM `essay` e JOIN `user` u ON u.id = e.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            ORDER BY e.created_at DESC, e.id DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<Essay> essayPage(@Param("kw") String keyword,
                          @Param("size") int size,
                          @Param("offset") int offset);

    @Select("""
            SELECT COUNT(*) FROM `essay` e JOIN `user` u ON u.id = e.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            """)
    long essayCount(@Param("kw") String keyword);

    @Select("""
            SELECT g.* FROM `essay_generate` g JOIN `user` u ON u.id = g.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            ORDER BY g.created_at DESC, g.id DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<EssayGenerate> generatePage(@Param("kw") String keyword,
                                     @Param("size") int size,
                                     @Param("offset") int offset);

    @Select("""
            SELECT COUNT(*) FROM `essay_generate` g JOIN `user` u ON u.id = g.user_id
            WHERE (#{kw} IS NULL OR u.username LIKE CONCAT('%', #{kw}, '%'))
            """)
    long generateCount(@Param("kw") String keyword);
}
