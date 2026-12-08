# Da Locomoção ao Estacionamento: Três Experiências sobre Mobilidade

Repositório dos três projectos desenvolvidos no domínio da mobilidade: uma plataforma robótica móvel (LabE-Bot), um sistema de reconhecimento de comandos de voz e a aplicação de estacionamento Estaciona.

Os projectos são independentes entre si. Este repositório reúne as implementações actuais, os materiais necessários à sua consulta e, sempre que possível, os elementos que permitem reproduzir o seu funcionamento.

## Projectos

### 01 — LabE-Bot

Código de controlo de uma plataforma robótica móvel, com controlo remoto por infravermelhos, seguimento de uma fonte luminosa através de fotodíodos e detecção e fuga de obstáculos com sensor ultrassónico.

- Código: [`01_LabE-Bot/CodigoFinal_2023/LabE_Bot.ino`](01_LabE-Bot/CodigoFinal_2023/LabE_Bot.ino)
- Instruções de utilização e requisitos: [`01_LabE-Bot/README.md`](01_LabE-Bot/readMe.md)

### 02 — Reconhecimento de Comandos de Voz

Implementação em Python de um sistema de reconhecimento de cinco comandos vocais — `FRENTE`, `TRAS`, `ESQUERDA`, `DIREITA` e `STOP` — e de rejeição de entradas que não correspondam a comandos válidos. A solução utiliza características acústicas, incluindo MFCC e características espectrais, e um classificador SVM. Inclui uma aplicação de reconhecimento local e outra que transmite o resultado por comunicação série para um ESP32.

- Código, base de dados, gravações e resultados: [`02_ComandoVoz/02_ProjectoMelhorado_2026/`](02_ComandoVoz/02_ProjectoMelhorado_2026/)
- Instalação, execução e reprodução: [`02_ComandoVoz/README.md`](02_ComandoVoz/readMe.md)

### 03 — Estaciona

Aplicação de apoio à consulta de parques de estacionamento, selecção de lugares e organização de reservas. Inclui um projecto Figma Make e uma implementação experimental para Android, desenvolvida em Kotlin com Jetpack Compose.

- Protótipo Figma Make: [`03_estaciona/02_appFigma_2026/`](03_estaciona/02_appFigma_2026/)
- Aplicação Android: [`03_estaciona/03_appAndroid_2026/`](03_estaciona/03_appAndroid_2026/)
- Instruções de consulta e execução: [`03_estaciona/README.md`](03_estaciona/readMe.md)

## Reprodução e limitações

As instruções específicas, dependências e limitações conhecidas de cada implementação encontram-se no README da respectiva pasta.

As versões disponibilizadas são protótipos académicos. Em particular, a aplicação Estaciona não comunica com parques reais, não processa pagamentos e não garante reservas efectivas. A demonstração de reconhecimento de voz com ESP32 depende também do hardware e do respectivo firmware.

## Relatório

O relatório final contém a informação detalhada sobre a concepção, construção e desenvolvimento de cada um dos três projectos.
Encontra-se na pasta a versão editável do relatório Mobi.tex.

## Autoria

Eva Paulo.
Trabalhos académicos originais desenvolvidos entre 2023 e 2024, na Universidade de Aveiro.
Foram recuperados, revistos e documentados em 2026.
