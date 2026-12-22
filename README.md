> [!IMPORTANT]
> Esse repositório não tem relação nenhuma com os colaboradores do MARS Patcher original. Isso é apenas um FORK sem relação nenhuma.

# Randovania-App (MARS Android)

Projeto aberto de aplicativo Android para executar localmente o patcher Python do MARS. O aplicativo recebe uma ROM original e um arquivo JSON de patch; não gera sementes e não distribui ROMs.

O projeto Android e as instruções de compilação estão na pasta [`android/`](android/README.md). Ele está configurado para Android 15 ou superior (`minSdk 35`) e para compilar/ter como alvo o Android 17 (`compileSdk`/`targetSdk 37`).

Os arquivos ASM base de Metroid Fusion são necessários para a aplicação do patch e não estão incluídos no repositório. Consulte as instruções para preparar esses arquivos antes de compilar o APK.

Este projeto e o código do patcher são distribuídos sob GPL-3.0. Use apenas ROMs obtidas legalmente.
