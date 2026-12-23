# Randovania MARS para Android

Este projeto Android aberto oferece uma interface nativa, vertical e adaptada a celulares para o Randovania e o patcher MARS. O app gera seeds de Metroid Fusion localmente com os presets oficiais incluídos e, em seguida, aplica os dados da seed à ROM fornecida pelo usuário. Não inclui ROMs e não requer conexão de rede durante a geração ou aplicação do patch.

## Compatibilidade

- Android 15 ou superior: `minSdk 35`.
- Compilação e alvo configurados para Android 17: `compileSdk 37` e `targetSdk 37`.
- Projeto Gradle com JDK 17; gerador e patcher executados no dispositivo com Python 3.12/Chaquopy.
- O APK inclui o código Python do Randovania e apenas os presets, bancos lógicos e dados de migração necessários; os recursos gráficos grandes do desktop são omitidos.
- Quando não há uma instalação nativa de `rustworkx` para o Android, o gerador usa uma implementação Python compatível incluída no app.

## Preparar os arquivos ASM

O patch de Metroid Fusion exige `m4rs.bps` e arquivos IPS adicionais. O workflow do GitHub Actions baixa os arquivos oficiais antes de compilar o APK. Para uma compilação local, instale `requests` (`python -m pip install requests`) e execute `python pull-assembly-patches.py` na raiz do repositório; os arquivos serão preparados em `src/mars_patcher/mf/data/patches/mf_u/asm/`. Eles não precisam ser adicionados ao commit. Não inclua ROMs no projeto ou no APK.

## Gerar um APK de depuração

1. Instale Android Studio, JDK 17, Gradle 8.13 e a plataforma Android SDK 37.
2. Para build local, prepare os patches ASM conforme a seção acima.
3. Abra a pasta `android/` no Android Studio e aguarde a sincronização do Gradle.
4. Use **Build > Build APK(s)**. O APK de depuração será criado em `android/app/build/outputs/apk/debug/app-debug.apk`.

Também é possível compilar pela linha de comando, na pasta `android/`, com:

```bash
gradle assembleDebug
```

## Usar o aplicativo

Instale o APK, escolha um preset e um número de seed (ou gere um aleatório), e toque em **Gerar seed offline**. Depois selecione uma ROM original de Metroid Fusion e o local de saída para aplicar o patch. A geração pode levar algum tempo e o progresso é exibido na tela. A ROM e todos os dados são processados localmente; o aplicativo não solicita acesso amplo ao armazenamento.

O projeto e o código do patcher são distribuídos sob a licença GPL-3.0 deste repositório. Use apenas ROMs obtidas legalmente.
