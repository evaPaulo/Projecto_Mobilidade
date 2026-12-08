# Reconhecimento de Comandos de Voz

Esta pasta contém a implementação remasterizada em Python do sistema de reconhecimento de comandos vocais e os materiais necessários à sua execução e avaliação.

A aplicação reconhece cinco comandos (`FRENTE`, `TRAS`, `ESQUERDA`, `DIREITA` e `STOP`) e contempla a classe `COMANDO_NAO_DETETADO` para rejeitar silêncio, ruído e palavras que não pertencem ao vocabulário de controlo. O processamento utiliza características MFCC, deltas e características espectrais, sendo o classificador SVM a solução seleccionada.

## Conteúdo

A implementação principal encontra-se em `02_ProjectoMelhorado_2026/`:

- `modelos/common.py` — preparação dos dados, extracção de características e funções comuns.
- `modelos/reconhecimento.py` — reconhecimento local através do microfone, sem ligação ao ESP32.
- `modelos/reco_esp32.py` — reconhecimento e transmissão do resultado por porta série para o ESP32 MASTER.
- `modelos/modelo_*.py` — implementações dos classificadores avaliados.
- `dataset.db` e `audio/` — base de dados e gravações utilizadas no treino.
- `teste/audio/` e `teste/gabarito.csv` — conjunto de teste e respectivas etiquetas.
- `avaliacoes/` e `resultadosIteracoes/` — resultados, previsões, relatórios e gráficos das avaliações.
- `requirements.txt` — dependências Python.

## Requisitos

- Python 3 instalado.
- Microfone funcional.
- Computador com permissões para gravar áudio.
- Para a demonstração com hardware: dois ESP32, ligação USB entre o computador e o ESP32 MASTER, comunicação BLE entre MASTER e SLAVE e os circuitos de saída (LEDs) correspondentes.

## Preparação do ambiente Python

Abre um terminal na pasta `02_ProjectoMelhorado_2026/` e cria um ambiente virtual:

```bash
python -m venv .venv
```

Activa-o:

**Windows (PowerShell):**

```powershell
.venv\Scripts\Activate.ps1
```

**Linux / macOS:**

```bash
source .venv/bin/activate
```

Instala as dependências:

```bash
python -m pip install --upgrade pip
pip install -r requirements.txt
```

Se a gravação de áudio não funcionar, verifica as permissões de acesso ao microfone e o dispositivo de entrada seleccionado pelo sistema operativo.

## Executar o reconhecimento sem ESP32

Para testar o classificador no próprio computador, executa a partir da pasta `02_ProjectoMelhorado_2026/`:

```bash
python modelos/reconhecimento.py
```

O programa carrega o modelo SVM existente em `avaliacoes/svm/modelo_svm.joblib`. Se o ficheiro do modelo não existir, tenta treiná-lo a partir de `dataset.db` e das gravações referenciadas nessa base de dados, guardando depois o modelo.

Depois de indicar que está pronto:

1. Carrega **ENTER** no terminal para iniciar uma gravação.
2. Pronuncia um dos cinco comandos durante a janela de gravação (3 segundos).
3. Consulta a classe prevista, a confiança e o resultado final.
4. Repete com ENTER ou termina com **Q**.

Este modo não necessita dos ESP32 e permite experimentar o reconhecimento e o mecanismo de rejeição localmente.

## Executar com ESP32

A versão de comunicação série é executada com:

```bash
python modelos/reco_esp32.py
```

Antes de executar:

1. Liga o ESP32 MASTER ao computador por USB.
2. Fecha o Monitor Série do Arduino IDE ou qualquer aplicação que esteja a utilizar a mesma porta.
3. Abre `modelos/reco_esp32.py` e altera `SERIAL_PORT` para a porta atribuída ao ESP32 no teu computador (por exemplo, `COM9` no Windows).
4. Confirma que `SERIAL_BAUD` corresponde à velocidade configurada no firmware do MASTER (o código Python está configurado para 115200 baud).
5. Confirma que os dois ESP32 estão programados com o firmware correspondente e que a ligação BLE entre MASTER e SLAVE está operacional.

O programa grava o áudio, classifica-o, aplica o limite de confiança e envia a classe final por série. O ESP32 MASTER encaminha a informação para o SLAVE através de BLE, que permite demonstrar a recepção do comando através dos LEDs.

**Nota sobre o hardware:** o ZIP disponibilizado contém o código Python, mas não inclui os sketches/firmwares dos dois ESP32. Para reproduzir integralmente a demonstração física a partir deste repositório, é necessário acrescentar esses ficheiros, identificar as placas e documentar as ligações dos LEDs e a configuração BLE. Sem esses elementos, é possível executar o reconhecimento local, mas não reconstruir de forma autónoma toda a demonstração com os microcontroladores.

## Avaliações e resultados

Os resultados das três iterações estão organizados em `resultadosIteracoes/it1/`, `it2/` e `it3/`. Cada pasta contém os resultados comparativos dos classificadores, relatórios e matrizes de confusão. A pasta `avaliacoes/svm/` reúne elementos associados ao modelo SVM e à análise do limite de confiança.

O script `gravar_testes.py` permite criar um novo conjunto de teste com 120 gravações. A execução cria ficheiros em `teste/audio/` e um gabarito em `teste/gabarito.csv`. Não o executes se pretendes preservar o conjunto de teste já incluído: o próprio script impede a substituição quando detecta ficheiros existentes.

## Notas de reprodução e integridade dos dados

- A base de dados `dataset.db` contém 1137 registos. Na cópia disponibilizada foram identificadas sete referências a ficheiros WAV que não estão presentes na pasta `audio/`. O código de preparação ignora gravações em falta; para reproduzir exactamente o conjunto de treino original, será necessário recuperar esses sete ficheiros ou documentar a sua ausência.
- Mantém `dataset.db` e a estrutura relativa da pasta `audio/`: os caminhos das gravações são guardados na base de dados relativamente à raiz deste projecto.
- Não apagues `teste/gabarito.csv` nem o mistures com os dados usados para treinar os modelos. O gabarito destina-se à avaliação do conjunto de teste.
- O script `modelos/reconhecimento.py` é o modo local recomendado para experimentar o reconhecimento sem hardware. O script `modelos/reco_esp32.py` requer a ligação série e o firmware dos ESP32.
