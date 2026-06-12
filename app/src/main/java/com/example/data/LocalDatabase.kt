package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val description: String,
    val category: String,
    val isDeductible: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "incomes")
data class Income(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val clientName: String,
    val description: String,
    val currency: String = "USD",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientName: String,
    val serviceDescription: String,
    val amount: Double,
    val dueDate: String,
    val status: String, // "Paid", "Overdue", "Sent", "Draft"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "mileage")
data class Mileage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val miles: Double,
    val purpose: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface FinanceDao {
    // Expenses
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    // Income
    @Query("SELECT * FROM incomes ORDER BY timestamp DESC")
    fun getAllIncomes(): Flow<List<Income>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncome(income: Income)

    // Invoices
    @Query("SELECT * FROM invoices ORDER BY timestamp DESC")
    fun getAllInvoices(): Flow<List<Invoice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: Invoice)

    @Update
    suspend fun updateInvoice(invoice: Invoice)

    @Query("DELETE FROM invoices WHERE id = :invoiceId")
    suspend fun deleteInvoiceById(invoiceId: Long)

    // Mileage
    @Query("SELECT * FROM mileage ORDER BY timestamp DESC")
    fun getAllMileage(): Flow<List<Mileage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMileage(mileage: Mileage)
}

@Database(entities = [Expense::class, Income::class, Invoice::class, Mileage::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "flowtax_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class FinanceRepository(private val dao: FinanceDao) {
    val allExpenses: Flow<List<Expense>> = dao.getAllExpenses()
    val allIncomes: Flow<List<Income>> = dao.getAllIncomes()
    val allInvoices: Flow<List<Invoice>> = dao.getAllInvoices()
    val allMileage: Flow<List<Mileage>> = dao.getAllMileage()

    suspend fun insertExpense(expense: Expense) = dao.insertExpense(expense)
    suspend fun deleteExpense(expense: Expense) = dao.deleteExpense(expense)

    suspend fun insertIncome(income: Income) = dao.insertIncome(income)

    suspend fun insertInvoice(invoice: Invoice) = dao.insertInvoice(invoice)
    suspend fun updateInvoice(invoice: Invoice) = dao.updateInvoice(invoice)
    suspend fun deleteInvoiceById(id: Long) = dao.deleteInvoiceById(id)

    suspend fun insertMileage(mileage: Mileage) = dao.insertMileage(mileage)
}
