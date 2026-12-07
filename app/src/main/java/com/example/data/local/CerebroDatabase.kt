package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CerebroDao {
    @Query("SELECT * FROM memory_nodes ORDER BY updatedAt DESC")
    fun observeNodes(): Flow<List<MemoryNodeEntity>>

    @Query("SELECT * FROM memory_nodes ORDER BY updatedAt DESC")
    suspend fun getAllNodesOnce(): List<MemoryNodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: MemoryNodeEntity): Long

    @Query("DELETE FROM memory_nodes WHERE id = :id")
    suspend fun deleteNode(id: Long)

    @Query("SELECT * FROM memory_edges")
    fun observeEdges(): Flow<List<MemoryEdgeEntity>>

    @Query("SELECT * FROM memory_edges")
    suspend fun getAllEdgesOnce(): List<MemoryEdgeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEdge(edge: MemoryEdgeEntity): Long

    @Query("DELETE FROM memory_edges WHERE sourceNodeId = :nodeId OR targetNodeId = :nodeId")
    suspend fun deleteEdgesForNode(nodeId: Long)

    @Query("SELECT * FROM synthesized_tools ORDER BY createdAt DESC")
    fun observeTools(): Flow<List<SynthesizedToolEntity>>

    @Query("SELECT * FROM synthesized_tools WHERE isActive = 1 ORDER BY createdAt DESC")
    suspend fun getActiveToolsOnce(): List<SynthesizedToolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTool(tool: SynthesizedToolEntity): Long

    @Query("UPDATE synthesized_tools SET isActive = :active WHERE id = :id")
    suspend fun setToolActive(id: Long, active: Boolean)

    @Query("UPDATE synthesized_tools SET executionCount = executionCount + 1 WHERE id = :id")
    suspend fun incrementToolExecution(id: Long)

    @Query("DELETE FROM synthesized_tools WHERE id = :id")
    suspend fun deleteTool(id: Long)

    @Query("SELECT * FROM code_artifacts ORDER BY updatedAt DESC")
    fun observeCodeArtifacts(): Flow<List<CodeArtifactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCodeArtifact(artifact: CodeArtifactEntity): Long

    @Query("DELETE FROM code_artifacts WHERE id = :id")
    suspend fun deleteCodeArtifact(id: Long)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessagesOnce(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()
}

@Database(
    entities = [
        MemoryNodeEntity::class,
        MemoryEdgeEntity::class,
        SynthesizedToolEntity::class,
        CodeArtifactEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CerebroDatabase : RoomDatabase() {
    abstract fun cerebroDao(): CerebroDao

    companion object {
        @Volatile
        private var INSTANCE: CerebroDatabase? = null

        fun getInstance(context: Context): CerebroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CerebroDatabase::class.java,
                    "ultron_cerebro_graph.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
