package br.edu.utfpr.vintem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contas_bancarias")
data class ContaBancaria(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nome: String,
    val instituicao: String,
    val saldoInicial: Double,
    val tipo: String = "Conta Corrente",
    val conectada: Boolean = false
)
