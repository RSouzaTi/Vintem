package br.edu.utfpr.vintem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cartoes_credito")
data class CartaoCredito(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nome: String,
    val bandeira: String,
    val limite: Double,
    val faturaAtual: Double = 0.0,
    val diaFechamento: Int = 1,
    val diaVencimento: Int = 10
)
