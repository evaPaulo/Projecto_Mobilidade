"""
Integração Serial para reconhecimento_tempo_real.py.

No script de reconhecimento:
1. Adiciona: import serial
2. Adiciona a configuração abaixo.
3. Abre a porta série uma vez no início.
4. Depois de calcular `resultado`, envia-o para o MASTER.

Instalação:
    pip install pyserial

Exemplo de integração (ajustar COM5 à porta do ESP32 MASTER no Windows):

    SERIAL_PORT = "COM5"
    SERIAL_BAUD = 115200

    ser = serial.Serial(SERIAL_PORT, SERIAL_BAUD, timeout=1)
    time.sleep(2)  # o ESP32 pode reiniciar ao abrir a porta série

Depois de:
    classe, confianca, resultado = reconhecer(modelo, audio)

Adicionar:
    ser.write((resultado + "\\n").encode("utf-8"))
    ser.flush()
    print("Enviado ao ESP32 MASTER:", resultado)

IMPORTANTE:
- Fecha o Monitor Série do Arduino IDE antes de executar Python.
- A porta COM tem de corresponder ao ESP32 MASTER.
- Não abras/feches a porta série em cada gravação; mantém-na aberta.
- Fecha a ligação no fim, por exemplo com `ser.close()` num bloco finally.
"""

import serial
import time

SERIAL_PORT = "COM5"  # ALTERAR para a porta COM do ESP32 MASTER
SERIAL_BAUD = 115200

def abrir_serial():
    """Abre a ligação USB Serial ao ESP32 MASTER."""
    ligacao = serial.Serial(SERIAL_PORT, SERIAL_BAUD, timeout=1)
    time.sleep(2)
    return ligacao

def enviar_resultado(ligacao, resultado):
    """Envia uma classe final ao MASTER, terminada por newline."""
    ligacao.write((resultado.strip().upper() + "\n").encode("utf-8"))
    ligacao.flush()
