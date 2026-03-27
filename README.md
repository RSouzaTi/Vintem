# 💰 Vintém - Controle Financeiro Pessoal

![Android](https://img.shields.io/badge/Platform-Android-brightgreen.svg)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)
![Room](https://img.shields.io/badge/Database-Room-orange.svg)
![MVVM](https://img.shields.io/badge/Architecture-MVVM-blue.svg)

O **Vintém** é um aplicativo Android nativo desenvolvido para ajudar usuários a gerenciarem suas finanças de forma simples, elegante e eficiente. O app permite o registro de receitas e despesas, visualização de gráficos de gastos e geração de relatórios detalhados.

---

## ✨ Funcionalidades

- **✅ Gestão de Lançamentos:** Adicione receitas e despesas com categoria, data e descrição.
- **🌓 Modo Escuro Nativo:** Interface adaptativa que respeita as configurações do sistema para maior conforto visual.
- **📊 Gráficos de Gastos:** Visualização por categorias utilizando a biblioteca *MPAndroidChart*.
- **📅 Resumo Mensal:** Tela exclusiva que agrupa automaticamente os totais de ganhos e gastos por mês/ano através de queries SQLite avançadas.
- **📄 Relatórios em PDF:** Gere um documento profissional com o histórico de lançamentos e salve diretamente na pasta de Downloads.
- **🗑️ Swipe-to-Delete:** Exclua itens deslizando para os lados, com opção de desfazer a ação instantaneamente via SnackBar.

---

## 🛠️ Tecnologias Utilizadas

- **Linguagem:** [Kotlin](https://kotlinlang.org/)
- **Arquitetura:** MVVM (Model-View-ViewModel)
- **Banco de Dados:** [Room Persistence Library](https://developer.android.com/training/data-storage/room)
- **Componentes de UI:** - View Binding
  - Material Design Components
  - LiveData & Flow
  - RecyclerView com ItemTouchHelper
- **Bibliotecas de Terceiros:**
  - [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart) (Gráficos)

---

## 📸 Layout

| Home (Light) | Resumo Mensal (Dark) | Gráfico Adaptativo |
| :---: | :---: | :---: |
| ![Home](https://via.placeholder.com/200x400?text=Home+Light) | ![Resumo](https://via.placeholder.com/200x400?text=Resumo+Dark) | ![Grafico](https://via.placeholder.com/200x400?text=Grafico+Dark) |

*(Dica: Substitua os links acima pelos prints reais que você tirar do seu celular/emulador)*

---

## 🚀 Como Rodar o Projeto

1. Certifique-se de ter o **Android Studio (Bumblebee ou superior)** instalado.
2. Clone este repositório:
   ```bash
   git clone [https://github.com/seu-usuario/vintem.git](https://github.com/seu-usuario/vintem.git)
