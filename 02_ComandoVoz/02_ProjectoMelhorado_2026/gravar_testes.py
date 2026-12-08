from pathlib import Path
import csv
import random
import uuid
from datetime import datetime
import sounddevice as sd
import soundfile as sf
import numpy as np

SAMPLE_RATE = 16000
DURATION = 3
CHANNELS = 1
N_POR_CLASSE = 20

ROOT = Path(__file__).resolve().parent
TEST_DIR = ROOT / "teste"
AUDIO_DIR = TEST_DIR / "audio"
GABARITO = TEST_DIR / "gabarito.csv"

COMANDOS = ["FRENTE", "TRAS", "ESQUERDA", "DIREITA", "STOP"]
# 20 exemplos de rejeição: 4 silêncio, 4 ruído e 12 palavras/frases aleatórias.
REJEICOES = (
    [("COMANDO_NAO_DETETADO", "SILENCIO")] * 4
    + [("COMANDO_NAO_DETETADO", "RUIDO")] * 4
    + [("COMANDO_NAO_DETETADO", "PALAVRAS_ALEATORIAS")] * 12
)

CAMPOS = ["sample_id", "audio_file", "correct_class", "rejection_type", "recorded_at"]

def preparar():
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)
    existentes = list(AUDIO_DIR.glob("*.wav"))
    if existentes or GABARITO.exists():
        raise SystemExit(
            "A pasta de teste já contém gravações ou gabarito. "
            "Não vou sobrescrever. Muda o nome da pasta ou guarda os ficheiros antigos."
        )

def criar_plano():
    plano = [(c, "") for c in COMANDOS for _ in range(N_POR_CLASSE)]
    plano.extend(REJEICOES)
    random.shuffle(plano)
    return plano

def gravar():
    preparar()
    plano = criar_plano()

    print("\nTESTE DE RECONHECIMENTO DE VOZ")
    print("Serão gravados 120 áudios, cada um com 3 segundos.")
    print("Carrega ENTER para iniciar cada gravação.")
    print("Não alteres nem apagues os ficheiros da pasta teste/audio.\n")

    with GABARITO.open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=CAMPOS)
        writer.writeheader()
        f.flush()

        for i, (classe, tipo) in enumerate(plano, start=1):
            if classe == "COMANDO_NAO_DETETADO":
                if tipo == "SILENCIO":
                    instrucao = "Fica em SILÊNCIO durante 3 segundos."
                elif tipo == "RUIDO":
                    instrucao = "Produz ruído não verbal durante 3 segundos (ex.: bater levemente na mesa)."
                else:
                    instrucao = "Diz uma palavra ou frase que NÃO seja um dos cinco comandos."
            else:
                instrucao = f"Diz claramente: {classe}"

            print(f"\nGravação {i}/{len(plano)}")
            print(instrucao)
            input("Carrega ENTER para gravar...")

            audio = sd.rec(
                int(SAMPLE_RATE * DURATION),
                samplerate=SAMPLE_RATE,
                channels=CHANNELS,
                dtype="float32"
            )
            sd.wait()
            audio = np.asarray(audio, dtype=np.float32).reshape(-1)

            sample_id = uuid.uuid4().hex
            nome = f"{sample_id}.wav"
            caminho = AUDIO_DIR / nome
            sf.write(caminho, audio, SAMPLE_RATE)

            writer.writerow({
                "sample_id": sample_id,
                "audio_file": f"teste/audio/{nome}",
                "correct_class": classe,
                "rejection_type": tipo,
                "recorded_at": datetime.now().isoformat(timespec="seconds")
            })
            f.flush()

            print(f"Gravação guardada: {nome}")

    print("\nConcluído: 120 gravações guardadas em teste/audio.")
    print("O gabarito está em teste/gabarito.csv.")
    print("Não coloques o gabarito à disposição dos programas dos modelos.")

if __name__ == "__main__":
    try:
        gravar()
    except KeyboardInterrupt:
        print("\nInterrompido. O gabarito contém as gravações concluídas.")
