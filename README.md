# 📱 Randovania-App (MARS Android APK)

Aplicativo nativo para Android (`.apk`) desenvolvido de forma independente para rodar o **MARS Patcher** (*Metroid Advance Randomizer System*) diretamente no celular, funcionando **100% offline** e eliminando a necessidade de usar emuladores de PC como o Winlator.

> [!IMPORTANT]
> Este projeto foca exclusivamente na criação e compilação de um **APK Android nativo** e independente. Não se trata de um site ou PWA.

---

## 🎯 Sobre o Projeto

O **Randovania-App** foi criado para permitir a aplicação de patches de randomização de jogos de GBA diretamente no sistema Android, sem depender de camadas de emulação pesadas ou de um computador.

### ✨ Principais Recursos
* **Aplicativo Android Nativo (`.apk`):** Instalação direta no aparelho, com acesso ao armazenamento local para ler e salvar ROMs.
* **Zero Winlator:** Roda nativamente na arquitetura ARM do Android, economizando bateria e memória RAM.
* **100% Offline:** Todo o núcleo do patcher e os arquivos necessários ficam empacotados dentro do próprio APK.
* **Sincronização Automatizada:** Utiliza *GitHub Actions* para buscar e manter os arquivos e patches ASM oficiais do MARS sempre atualizados no repositório.

> [!NOTE]
> **Escopo Atual:** O aplicativo está sendo estruturado com foco inicial no **Metroid Fusion (USA)**. O suporte ao **Metroid Zero Mission** será adicionado no futuro, assim que sua base no repositório original estiver concluída.

---

## ⚙️ Como Funciona (Arquitetura)

1. **Bot Sincronizador (`sync-mars.yml`):** Um fluxo automatizado do *GitHub Actions* busca o código mais recente do `mars-patcher-py` e executa o script oficial de extração dos patches assembly compilados (`pull-assembly-patches.py`), salvando os arquivos prontos na pasta `mars-core/`.
2. **Empacotamento Nativo (APK):** O código do aplicativo Android consome a estrutura da pasta `mars-core/` para aplicar as modificações diretamente nos bytes da ROM selecionada pelo usuário no dispositivo.

---

## 📲 Como Instalar e Usar

1. Acesse a aba **[Releases](../../releases)** deste repositório e baixe o arquivo `.apk` mais recente.
2. Instale o aplicativo no seu dispositivo Android (pode ser necessário permitir a instalação de fontes desconhecidas no seu gerenciador ou navegador).
3. Abra o **Randovania-App**, conceda a permissão de acesso aos arquivos e selecione a sua ROM limpa de **Metroid Fusion (USA)**.
4. Configure as opções e gere a sua ROM patcheada direto na memória do celular para abrir no seu emulador de GBA favorito.

> [!TIP]
> Como todo o processamento ocorre offline dentro do próprio APK, você pode gerar suas sementes e aplicar patches mesmo sem conexão com a internet.

---

## ⚠️ Aviso Legal e Créditos

> [!WARNING]
> Este repositório e o APK gerado **não contêm e não distribuem** nenhuma ROM protegida por direitos autorais. O usuário deve fornecer sua própria cópia legal de *Metroid Fusion* para utilizar o aplicativo.

* **Créditos:** Toda a engenharia reversa, estrutura de patches ASM e lógica original do MARS pertencem aos desenvolvedores do projeto [MetroidAdvRandomizerSystem (mars-patcher-py)](https://github.com) e à equipe do [Randovania](https://github.com).
