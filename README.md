# 💰 Vintém - Controle Financeiro Pessoal

![Android](https://img.shields.io/badge/Platform-Android-brightgreen.svg)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-1D5C63.svg)
![Room](https://img.shields.io/badge/Database-Room-orange.svg)
![MVVM](https://img.shields.io/badge/Architecture-MVVM-blue.svg)

O **Vintém** é um aplicativo Android nativo desenvolvido em **Kotlin + Jetpack Compose** para ajudar no controle financeiro pessoal de forma moderna, rápida e 100% local.

---

## ✨ Funcionalidades

- **🏠 Dashboard Principal:** Card mensal (*Saldo do mês*, *Receitas* e *Despesas* com navegação entre meses e botão de ocultar valores), **Pendências**, **Contas!**, **Cartões de Crédito**, **Gráfico de Despesas por Categoria** e **Meus Objetivos**.
- **➕ Ações Rápidas no Botão `+`:** Menu expansível em arco com 4 sub-botões circulares — **Transferência**, **Receita**, **Despesa Cartão** e **Despesa**.
- **🧭 Menu Inferior (5 itens):** `Principal` • `Transações` • `+` • `Planejamento` • `Mais`.
- **📂 Menu Mais (Gerenciar e Geral):**
  - **Gerenciar:** Contas, Cartões de Crédito, Categorias personalizadas, Tags, Objetivos, **Importar Dados** (*Captura automática de notificações bancárias para 17 bancos brasileiros*, *SMS*, *OFX*, *CSV* e *XLS*), **Exportar Relatório** (*XLS*, *CSV* e *PDF*), **Cards da Tela Inicial** (ativar/desativar), **Calculadoras** (*Juros Compostos*, *Parcelamento* e *50/30/20*), **Modo Viagem** e **Lembrete Diário** (com notificação real).
  - **Geral:** **Gráficos** (categorias + evolução mensal), **Meu Desempenho** (score financeiro e taxa de poupança), **Balanço Mensal** e **Calendário Financeiro**.
- **🎨 Identidade Visual:** Paleta costeira (**Bruma Costeira** `#E3EFF4`, **Verde Enseada** `#1D5C63` e **Amarelo Farol** `#F78538`), suporte completo a Modo Escuro e ícone adaptativo/monocromático (Material You).

---

## 🛠️ Tecnologias Utilizadas

- **Linguagem:** Kotlin
- **UI:** Jetpack Compose + Material 3 (100% Compose, sem layouts XML)
- **Arquitetura:** MVVM (`ViewModel`, `LiveData`, `StateFlow` e `Repository`)
- **Banco de Dados:** Room Persistence Library (v3 com migração segura `MIGRATION_2_3`)
- **Recursos Android:** `NotificationListenerService`, `AlarmManager`, `PdfDocument`, `FileProvider` e Storage Access Framework (SAF)

---

## 🚀 Como Rodar o Projeto

1. Clone este repositório:
   ```bash
   git clone https://github.com/RSouzaTi/Vintem.git
   ```
2. Abra a pasta no **Android Studio** e aguarde a sincronização do Gradle.
3. Execute no emulador ou dispositivo Android (API 24+).
