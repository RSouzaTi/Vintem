package br.edu.utfpr.vintem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "objetivos")
data class Objetivo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titulo: String,
    val valorAlvo: Double,
    val valorAtual: Double = 0.0,
    val prazo: String = ""
)
