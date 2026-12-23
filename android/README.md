# Randovania MARS para Android

Este projeto Android aberto oferece uma interface nativa, vertical e adaptada a celulares para o patcher Python deste repositório. A tela em tema escuro organiza a ROM, o JSON da seed e o destino em etapas separadas, com a ação principal sempre acessível. O app recebe uma ROM fornecida pelo usuário e um arquivo JSON de patch, executa `mars_patcher` localmente e salva a ROM resultante. Não gera sementes nem inclui ROMs.

## Compatibilidade

- Android 15 ou superior: `minSdk 35`.
- Compilação e alvo configurados para Android 17: `compileSdk 37` e `targetSdk 37`.
- Projeto Gradle com JDK 17; código do patcher executado no dispositivo com Python 3.10/Chaquopy.

## Preparar os arquivos ASM

O patch base de Metroid Fusion exige `m4rs.bps` e, dependendo das opções do JSON, arquivos IPS adicionais em `src/mars_patcher/mf/data/patches/mf_u/asm/`. Eles não estão versionados neste repositório. Coloque ali os arquivos que você fornecer antes de compilar; não inclua ROMs no projeto ou no APK.

## Gerar um APK de depuração

1. Instale Android Studio, JDK 17, Gradle 8.13 e a plataforma Android SDK 37.
2. Copie os arquivos ASM fornecidos para o caminho indicado acima.
3. Abra a pasta `android/` no Android Studio e aguarde a sincronização do Gradle.
4. Use **Build > Build APK(s)**. O APK de depuração será criado em `android/app/build/outputs/apk/debug/app-debug.apk`.

Também é possível compilar pela linha de comando, na pasta `android/`, com:

```bash
gradle assembleDebug
```

## Usar o aplicativo

Instale o APK, escolha uma ROM original suportada, escolha o JSON de patch gerado para o MARS e selecione o local do arquivo de saída. A ROM e o JSON são processados localmente; o aplicativo não solicita acesso amplo ao armazenamento.

O projeto e o código do patcher são distribuídos sob a licença GPL-3.0 deste repositório. Use apenas ROMs obtidas legalmente.
