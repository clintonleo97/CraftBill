package com.craftbill.invoice.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CraftBillDao {

    // Businesses
    @Query("SELECT * FROM business_profile ORDER BY id ASC")
    fun observeBusinesses(): Flow<List<BusinessProfileEntity>>

    @Query("SELECT * FROM business_profile ORDER BY id ASC")
    suspend fun getBusinessesOnce(): List<BusinessProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusiness(profile: BusinessProfileEntity): Long

    @Delete
    suspend fun deleteBusiness(profile: BusinessProfileEntity)

    // Clients
    @Query("SELECT * FROM clients ORDER BY name ASC")
    fun observeClients(): Flow<List<ClientEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClient(client: ClientEntity): Long

    @Delete
    suspend fun deleteClient(client: ClientEntity)

    // Saved Items Catalog
    @Query("SELECT * FROM saved_items ORDER BY name ASC")
    fun observeSavedItems(): Flow<List<SavedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedItem(item: SavedItemEntity): Long

    @Delete
    suspend fun deleteSavedItem(item: SavedItemEntity)

    // Documents
    @Transaction
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentWithItems>>

    @Transaction
    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getDocumentWithItems(id: Long): DocumentWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<LineItemEntity>)

    @Query("DELETE FROM line_items WHERE documentId = :documentId")
    suspend fun deleteLineItemsForDocument(documentId: Long)

    @Transaction
    suspend fun saveDocumentWithItems(
        document: DocumentEntity,
        items: List<LineItemEntity>
    ): Long {
        val docId = if (document.id == 0L) {
            insertDocument(document)
        } else {
            updateDocument(document)
            deleteLineItemsForDocument(document.id)
            document.id
        }
        val boundItems = items.map { it.copy(id = 0, documentId = docId) }
        if (boundItems.isNotEmpty()) {
            insertLineItems(boundItems)
        }
        return docId
    }
}
