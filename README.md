# Natal TV

App para Android TV / TV Box com:

- **Contagem regressiva para o Natal** (dias + horas/min/seg, atualiza a cada segundo)
- **Apps da Play Store**: grade de apps populares que abre a página de cada um na loja, mais um botão para abrir a Play Store
- **Plugins**: escolha um `.apk` (pendrive/armazenamento) e instale pelo instalador do Android

## Como gerar o APK

1. Abra a pasta no **Android Studio** (ele baixa o Gradle e o SDK sozinho).
2. `Build > Build APK(s)` e instale na TV Box (via pendrive, `adb install` ou "Send Files to TV").

## Observações

- Navegação feita para controle remoto (D-pad): os itens têm destaque dourado ao focar.
- O Google Play não tem API pública para listar a loja inteira. Por isso a lista de apps fica
  em `MainActivity.kt` (`storeApps`): edite nome e ID do pacote para trocar os apps exibidos.
- Instalar plugin exige permitir "apps desconhecidos" para o Natal TV (o app abre essa
  configuração sozinho na primeira vez). O Android sempre pede confirmação do usuário.
- TV Boxes sem Google Play (ROMs genéricas) abrem a página da loja no navegador.

## Gerar o APK sem Android Studio (GitHub Actions)

1. Crie um repositório no GitHub e envie esta pasta (inclui `.github/workflows/build-apk.yml`).
2. Aba **Actions > Gerar APK > Run workflow** (ou é automático a cada push).
3. Ao terminar, baixe o artefato **NatalTV-apk** (contém `app-debug.apk`).
