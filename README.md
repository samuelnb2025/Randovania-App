# 🚀 Randovania-App (MARS Web/Android Port)

Um aplicativo independente desenvolvido para rodar o **MARS Patcher** (*Metroid Advance Randomizer System*) diretamente no Android, funcionando **100% offline** e sem a necessidade de usar emuladores de PC como o Winlator.

---

## 🎯 Sobre o Projeto

O **Randovania-App** foi criado para resolver a limitação técnica de executar ferramentas de randomização baseadas em Python/PC em dispositivos móveis. Em vez de emular um ambiente Windows ou compilar bibliotecas pesadas, este projeto porta a lógica de manipulação binária para JavaScript puro, processando as ROMs localmente no hardware do próprio celular.

### ✨ Principais Recursos
* **Sem Winlator ou PC:** Roda nativamente no motor web do Android.
* **Suporte Offline (PWA):** Pode ser instalado na tela inicial do celular e utilizado sem conexão com a internet (similar ao funcionamento do MFOR).
* **Sincronização Automatizada:** Utiliza *GitHub Actions* para buscar e manter os arquivos e patches ASM oficiais do MARS sempre atualizados no repositório.
* **Foco Atual:** Suporte estruturado para **Metroid Fusion (USA)** *(suporte a Metroid Zero Mission planejado para o futuro)*.

---

## ⚙️ Como Funciona (Arquitetura)

1. **Bot Sincronizador (`sync-mars.yml`):** Um robô automatizado baixa o código-fonte mais recente do `mars-patcher-py` e executa o script oficial de coleta dos patches assembly compilados (`pull-assembly-patches.py`), salvando tudo na pasta `mars-core/`.
2. **Processamento Local (Client-Side):** A interface em HTML/JS lê o arquivo `.gba` fornecido pelo usuário via `ArrayBuffer` e aplica as modificações diretamente na memória do navegador. Nenhum arquivo de jogo é enviado para servidores externos.

---

## 📱 Como Usar no Android

1. Acesse o link do aplicativo via GitHub Pages: `https://github.io`
2. Aguarde o carregamento inicial (o *Service Worker* salvará os arquivos em cache para uso offline).
3. *(Opcional)* No menu do seu navegador (ex: Brave, Chrome), toque em **"Adicionar à tela inicial"** ou **"Instalar aplicativo"** para usá-lo em tela cheia como um app nativo.
4. Selecione a sua ROM limpa de **Metroid Fusion (USA)**, configure as opções desejadas e baixe a ROM patcheada para jogar no seu emulador de GBA favorito.

---

## 🛠️ Tecnologias Utilizadas

* **HTML5 / CSS3 / JavaScript (ES6+)** — Interface e manipulação binária (`DataView` / `ArrayBuffer`).
* **PWA (Service Workers & Web Manifest)** — Cache local e execução offline.
* **GitHub Actions & Python** — Automação e extração de dependências ASM.

---

## ⚠️ Aviso Legal e Créditos

* **Aviso:** Este projeto **não** contém nem distribui nenhuma ROM protegida por direitos autorais. Você deve fornecer sua própria cópia legal de *Metroid Fusion* para aplicar os patches.
* **Créditos:** Toda a engenharia reversa, estrutura de patches ASM e lógica original do MARS pertencem aos desenvolvedores do projeto [MetroidAdvRandomizerSystem (mars-patcher-py)](https://github.com) e à equipe do [Randovania](https://github.com).
