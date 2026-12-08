# Estaciona — Aplicação de Estacionamento

Esta pasta reúne as duas concretizações digitais da aplicação Estaciona desenvolvidas em 2026: um projecto Figma Make e uma implementação experimental para Android, desenvolvida em Kotlin com Jetpack Compose.

A aplicação permite percorrer um fluxo de consulta de parques, selecção de lugares, escolha de data e horário, organização de reservas e consulta de informação associada ao utilizador.

## 1. Protótipo Figma Make

Pasta: `02_appFigma_2026/`

Ficheiros principais:

- `estaciona..make` — ficheiro de projecto/exportação do Figma Make.
- `imagens/` — imagens de referência dos ecrãs do protótipo.

O ficheiro `.make` é o artefacto principal a preservar para consulta ou recuperação do projecto no Figma Make. Não o renomeies para `.fig`: trata-se de um formato de projecto/exportação próprio. Para voltar a trabalhar no protótipo, utiliza a funcionalidade de abertura ou recuperação de projectos `.make` disponibilizada pela versão do Figma Make utilizada. A disponibilidade exacta dessa opção depende da plataforma e da versão em utilização.

A pasta `imagens/` permite consultar visualmente os ecrãs sem abrir o projecto. Não substitui o ficheiro `.make` quando se pretende recuperar o protótipo editável.

## 2. Aplicação Android (Kotlin / Jetpack Compose)

Pasta do projecto Android: `03_appAndroid_2026/estaciona/`

A aplicação foi desenvolvida em Kotlin, utilizando Jetpack Compose. O código principal encontra-se em `app/src/main/java/com/example/estaciona/MainActivity.kt`; os recursos gráficos, temas e configurações encontram-se nas restantes pastas de `app/src/main/`.

### Requisitos

- Android Studio.
- Android SDK compatível com a configuração do projecto (o `build.gradle.kts` da aplicação declara `compileSdk 37` e `minSdk 24`).
- Dispositivo Android ou emulador com API 24 ou superior.
- JDK compatível com a configuração Gradle/Android do projecto.

### Abrir e executar

1. Abre o Android Studio.
2. Selecciona **Open** e indica a pasta `03_appAndroid_2026/estaciona/`.
3. Aguarda a sincronização Gradle.
4. Selecciona um dispositivo físico ou emulador.
5. Executa a configuração `app` através de **Run**.

**Estado dos ficheiros de configuração nesta cópia:** a pasta Android incluída no ZIP não contém a pasta `gradle/wrapper/` nem o ficheiro `gradle/libs.versions.toml`, embora os scripts Gradle façam referência ao catálogo de versões `libs`. Assim, a sincronização/compilação não está ainda reproduzível apenas com os ficheiros actualmente presentes. Antes de publicar o repositório, acrescenta o Gradle Wrapper completo e o catálogo `gradle/libs.versions.toml` correspondente ao projecto original. Não inventes versões: recupera estes ficheiros da instalação original do projecto Android Studio.

### O que esperar da aplicação

A implementação é um protótipo funcional para demonstração de interfaces e fluxos de utilização. Os dados dos parques e dos lugares são de demonstração; a aplicação não está ligada a operadores de estacionamento, não efectua pagamentos reais e não constitui um sistema de reservas em produção. A confirmação e o bilhete apresentados fazem parte do fluxo experimental.

## Limitações comuns

As duas versões digitais são concretizações independentes do conceito Estaciona. O protótipo Figma Make documenta a experiência interactiva e a implementação Android demonstra a sua concretização numa aplicação móvel. Não existe sincronização de dados entre ambas nem ligação a um serviço real de estacionamento.
