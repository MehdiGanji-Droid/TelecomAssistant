package ir.telecom.assistant.data

import androidx.room.*

@Entity(tableName = "customers", indices = [Index(value = ["mobile"], unique = false), Index(value = ["landline"])])
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mobile: String = "",
    val landline: String = "",
    val address: String = "",
    val city: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "jobs", indices = [Index("customerId"), Index("source"), Index("status")])
data class Job(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val requestNo: String = "",
    val type: String,
    val source: String,
    val status: String = "جدید",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ledger")
data class LedgerEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountToman: Long,
    val kind: String,
    val source: String,
    val category: String = "",
    val confirmed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC") fun observeAll(): kotlinx.coroutines.flow.Flow<List<Customer>>
    @Insert suspend fun insert(item: Customer): Long
    @Update suspend fun update(item: Customer)
    @Delete suspend fun delete(item: Customer)
}
@Dao interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY createdAt DESC") fun observeAll(): kotlinx.coroutines.flow.Flow<List<Job>>
    @Insert suspend fun insert(item: Job): Long
    @Update suspend fun update(item: Job)
    @Delete suspend fun delete(item: Job)
}
@Dao interface LedgerDao {
    @Query("SELECT * FROM ledger ORDER BY createdAt DESC") fun observeAll(): kotlinx.coroutines.flow.Flow<List<LedgerEntry>>
    @Insert suspend fun insert(item: LedgerEntry): Long
    @Update suspend fun update(item: LedgerEntry)
    @Delete suspend fun delete(item: LedgerEntry)
}

@Database(entities = [Customer::class, Job::class, LedgerEntry::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customers(): CustomerDao
    abstract fun jobs(): JobDao
    abstract fun ledger(): LedgerDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: android.content.Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "telecom-assistant.db").build().also { INSTANCE = it }
        }
    }
}
