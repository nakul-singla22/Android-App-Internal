package com.example.data

import kotlinx.coroutines.flow.Flow

class CashTransactionRepository(private val dao: CashTransactionDao) {
    val allTransactions: Flow<List<CashTransaction>> = dao.getAllTransactions()

    suspend fun insert(transaction: CashTransaction) {
        dao.insertTransaction(transaction)
    }

    suspend fun update(transaction: CashTransaction) {
        dao.updateTransaction(transaction)
    }

    suspend fun delete(transaction: CashTransaction) {
        dao.deleteTransaction(transaction)
    }

    suspend fun getById(id: Int): CashTransaction? = dao.getTransactionById(id)
}
