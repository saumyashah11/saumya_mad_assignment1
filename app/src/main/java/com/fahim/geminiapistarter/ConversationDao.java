package com.fahim.geminiapistarter;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ConversationDao {
    @Insert
    void insert(Conversation conversation);

    @Query("SELECT * FROM conversations ORDER BY timestamp DESC")
    List<Conversation> getAllConversations();

    @Query("SELECT * FROM conversations WHERE category = :category ORDER BY timestamp DESC")
    List<Conversation> getConversationsByCategory(String category);

    @Query("SELECT * FROM conversations WHERE timestamp >= :startDate AND timestamp <= :endDate ORDER BY timestamp DESC")
    List<Conversation> getConversationsByDateRange(long startDate, long endDate);

    @Query("DELETE FROM conversations WHERE id = :id")
    void deleteConversation(int id);

    @Query("DELETE FROM conversations")
    void deleteAllConversations();
}

