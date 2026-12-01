package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CierreDao {

    @Query("SELECT * FROM cierres ORDER BY fechaIso DESC, actualizadoEnMs DESC")
    fun observarTodos(): Flow<List<CierreEntity>>

    @Query("SELECT * FROM cierres ORDER BY fechaIso DESC, actualizadoEnMs DESC")
    suspend fun obtenerTodosSnapshot(): List<CierreEntity>

    @Query("SELECT * FROM cierres WHERE fechaIso = :fechaIso AND tecnico = :tecnico LIMIT 1")
    suspend fun buscarPorFechaYTecnico(fechaIso: String, tecnico: String): CierreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazar(cierre: CierreEntity): Long

    @Query("DELETE FROM cierres WHERE id = :id")
    suspend fun eliminarPorId(id: Long)

    @Query("DELETE FROM cierres")
    suspend fun eliminarTodos()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarLote(cierres: List<CierreEntity>)

    @Transaction
    suspend fun reemplazarTodo(cierres: List<CierreEntity>) {
        eliminarTodos()
        insertarLote(cierres)
    }
}
