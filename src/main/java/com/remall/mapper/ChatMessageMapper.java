package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    /**
     * 查询会话的历史消息（按时间升序）
     */
    @Select("SELECT * FROM chat_messages WHERE chat_id = #{chatId} ORDER BY created_at ASC")
    List<ChatMessage> selectByChatId(@Param("chatId") Long chatId);

    /**
     * 将会话中对方发来的消息标记为已读
     */
    @Update("UPDATE chat_messages SET is_read = 1 WHERE chat_id = #{chatId} AND sender_id != #{myUserId} AND is_read = 0")
    int markAsRead(@Param("chatId") Long chatId, @Param("myUserId") Long myUserId);
}
