# LabE-Bot — Código de controlo

Esta pasta contém o sketch Arduino utilizado para controlar a plataforma móvel LabE-Bot:

- `CodigoFinal_2023/LabE_Bot.ino` — código principal a carregar no microcontrolador.

## Funcionalidades implementadas

O programa reúne três modos de funcionamento, seleccionados através do comando recebido pelo receptor de infravermelhos:

- **Controlo remoto:** descodificação de comandos IR no protocolo NEC e execução de movimentos direccionais ou paragem.
- **Seguimento de uma fonte luminosa:** leitura dos dois fotodíodos ligados às entradas analógicas A4 e A5 e correcção da direcção do movimento.
- **Detecção e fuga de obstáculos:** leitura da distância através do sensor ultrassónico e alteração do movimento quando é detectado um obstáculo próximo.

O código também disponibiliza funções de controlo dos motores e de definição da velocidade.

## Requisitos

- Plataforma LabE-Bot montada, com motores e electrónica compatíveis com o sketch.
- Ambiente Arduino IDE.
- Biblioteca **AFMotor**, compatível com o Adafruit Motor Shield V1 utilizado no projecto.
- Biblioteca **NewPing**, para o sensor ultrassónico.
- Receptor de infravermelhos compatível com a descodificação NEC.
- Dois fotodíodos e um sensor ultrassónico.

O microcontrolador e o shield têm de ser compatíveis com a biblioteca AFMotor e com a utilização de Timer1 e da interrupção externa associada ao pino digital 2. A escolha exacta da placa deve corresponder ao hardware físico utilizado.

## Ligações consideradas pelo código

| Componente | Pino / ligação no sketch |
|---|---|
| Receptor IR | Pino digital 2 (interrupção externa) |
| Trigger do sensor ultrassónico | Pino digital 12 |
| Echo do sensor ultrassónico | Pino digital 11 |
| Fotodíodo 1 | Entrada analógica A4 |
| Fotodíodo 2 | Entrada analógica A5 |
| Motor esquerdo | Saída M1 do shield AFMotor |
| Motor direito | Saída M2 do shield AFMotor |

Confirma sempre a correspondência entre estas ligações e a montagem física antes de alimentar o circuito.

## Como carregar e executar

1. Instala o Arduino IDE.
2. Instala as bibliotecas **AFMotor** e **NewPing** através do gestor de bibliotecas ou dos respectivos pacotes compatíveis.
3. Abre `CodigoFinal_2023/LabE_Bot.ino` no Arduino IDE.
4. Liga a placa ao computador por USB.
5. Selecciona a placa e a porta série correspondentes ao hardware utilizado.
6. Compila e carrega o sketch.
7. Desliga a alimentação antes de alterar ligações. Na primeira experiência, mantém as rodas suspensas ou o robot numa zona livre para verificar o sentido dos motores e a resposta aos comandos.

O programa inicia a comunicação série a **9600 baud**. Esta ligação pode ser consultada no Monitor Série do Arduino IDE para observar as mensagens de diagnóstico.

## Utilização

Com o hardware ligado e o sketch carregado, utiliza o comando IR para seleccionar os modos e os movimentos previstos na implementação. O descodificador reconhece comandos NEC e o `switch` principal associa os códigos recebidos às funções de movimento, paragem, seguimento luminoso e detecção ultrassónica.

Os códigos NEC específicos dependem do comando utilizado. Se o comando IR não corresponder aos valores previstos no sketch, será necessário verificar o comando e a descodificação antes de alterar o mapeamento.

## Notas

- O sketch controla directamente o hardware; não é uma simulação executável apenas no computador.
- A biblioteca AFMotor destina-se ao shield de motores da geração V1. Não é intercambiável com bibliotecas de shields mais recentes sem alterações ao código.
- Verifica a alimentação dos motores, a polaridade e a orientação dos fotodíodos antes dos ensaios.
- O código não substitui a validação eléctrica da montagem. Não alteres ligações com o circuito alimentado.
