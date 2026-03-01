package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.UserChat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserChatMapper extends BaseMapper<UserChat> {

    /**
     * 查询用户的所有聊天会话列表（联表查询对方用户信息）
     */
    @Select("""
            SELECT uc.chat_id, uc.user1_id, uc.user2_id, uc.last_message, uc.last_message_at,
                   uc.user1_unread, uc.user2_unread, uc.status, uc.created_at,
                   CASE WHEN uc.user1_id = #{userId} THEN u2.user_id ELSE u1.user_id END AS other_user_id,
                   CASE WHEN uc.user1_id = #{userId} THEN u2.nickname ELSE u1.nickname END AS other_nickname,
                   CASE WHEN uc.user1_id = #{userId} THEN COALESCE(u2.nickname, u2.username) ELSE COALESCE(u1.nickname, u1.username) END AS other_name,
                   CASE WHEN uc.user1_id = #{userId} THEN u2.avatar ELSE u1.avatar END AS other_avatar,
                   CASE WHEN uc.user1_id = #{userId} THEN uc.user1_unread ELSE uc.user2_unread END AS my_unread
            FROM user_chats uc
            LEFT JOIN users u1 ON uc.user1_id = u1.user_id
            LEFT JOIN users u2 ON uc.user2_id = u2.user_id
            WHERE (uc.user1_id = #{userId} OR uc.user2_id = #{userId})
              AND uc.status = 0
            ORDER BY uc.last_message_at DESC
            """)
    List<Map<String, Object>> selectChatListByUserId(@Param("userId") Long userId);

    /**
     * 查询两用户之间的会话（存在则返回，不存在返回null）
     */
    @Select("SELECT * FROM user_chats WHERE (user1_id=#{user1Id} AND user2_id=#{user2Id}) OR (user1_id=#{user2Id} AND user2_id=#{user1Id}) LIMIT 1")
    UserChat selectByTwoUsers(@Param("user1Id") Long user1Id, @Param("user2Id") Long user2Id);
}
