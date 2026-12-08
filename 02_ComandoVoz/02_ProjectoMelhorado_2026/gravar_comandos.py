
import re
import sqlite3
import uuid
from datetime import datetime
from pathlib import Path
from unicodedata import normalize

import sounddevice as sd
import soundfile as sf


# CONFIGURAÇÃO

SAMPLE_RATE = 16000
DURATION = 3
CHANNELS = 1
SAMPLES_PER_COMMAND = 10

COMMANDS = [
    "FRENTE",
    "TRAS",
    "DIREITA",
    "ESQUERDA",
    "STOP"
]

BASE_DIR = Path(__file__).parent
AUDIO_DIR = BASE_DIR / "audio"
DB_PATH = BASE_DIR / "dataset.db"


# IDENTIFICADORES

def safe_filename(text):
    text = normalize("NFKD", text).encode("ascii", "ignore").decode()
    text = re.sub(r"[^a-zA-Z0-9_-]+", "_", text)
    return text.strip("_")


# BASE DE DADOS

def initialize_database():
    with sqlite3.connect(DB_PATH) as connection:
        connection.execute("""
            CREATE TABLE IF NOT EXISTS recordings (
                recording_id TEXT PRIMARY KEY,
                label TEXT NOT NULL,
                participant_id TEXT,
                session_id TEXT,
                timestamp TEXT NOT NULL,
                sample_rate INTEGER NOT NULL,
                duration REAL NOT NULL,
                audio_file TEXT NOT NULL,
                expected_output TEXT
            )
        """)

        columns = [
            column[1]
            for column in connection.execute(
                "PRAGMA table_info(recordings)"
            ).fetchall()
        ]

        if "expected_output" not in columns:
            connection.execute("""
                ALTER TABLE recordings
                ADD COLUMN expected_output TEXT
            """)


def session_has_category(participant_id, session_id):
    with sqlite3.connect(DB_PATH) as connection:
        result = connection.execute("""
            SELECT COUNT(*)
            FROM recordings
            WHERE participant_id = ?
              AND session_id = ?
              AND label IN (?, ?, ?, ?, ?)
        """, (participant_id, session_id, *COMMANDS)).fetchone()

    return result[0] > 0


# GRAVAÇÃO

def record_audio():
    audio = sd.rec(
        int(DURATION * SAMPLE_RATE),
        samplerate=SAMPLE_RATE,
        channels=CHANNELS,
        dtype="float32"
    )

    sd.wait()
    return audio


# GUARDAR GRAVAÇÃO

def save_recording(audio, participant_id, session_id, category, number):

    recording_id = str(uuid.uuid4())
    timestamp = datetime.now().isoformat(timespec="seconds")

    participant_file = safe_filename(participant_id)
    session_file = safe_filename(session_id)

    filename = (
        f"{participant_file}_{session_file}_"
        f"{category}_{number:02d}.wav"
    )

    session_dir = AUDIO_DIR / participant_file / session_file
    session_dir.mkdir(parents=True, exist_ok=True)

    audio_path = session_dir / filename

    if audio_path.exists():
        raise FileExistsError(f"Ficheiro já existente: {filename}")

    sf.write(audio_path, audio, SAMPLE_RATE)

    try:
        with sqlite3.connect(DB_PATH) as connection:
            connection.execute("""
                INSERT INTO recordings (
                    recording_id, label, participant_id,
                    session_id, timestamp, sample_rate,
                    duration, audio_file, expected_output
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, (
                recording_id,
                category,
                participant_id,
                session_id,
                timestamp,
                SAMPLE_RATE,
                DURATION,
                audio_path.relative_to(BASE_DIR).as_posix(),
                category
            ))

    except Exception:
        audio_path.unlink(missing_ok=True)
        raise

    print(f"Guardado: {filename}")


# PROGRAMA PRINCIPAL

def main():

    print("=" * 50)
    print("          RECOLHA DOS COMANDOS")
    print("=" * 50)

    participant_id = input("\nIdentificador do participante: ").strip()
    session_id = input("Identificador da sessão: ").strip()

    if not participant_id or not session_id:
        print("Os identificadores são obrigatórios.")
        return

    initialize_database()

    if session_has_category(participant_id, session_id):
        print("\nJá existem gravações de comandos nesta sessão.")
        print("Utiliza outro identificador de sessão.")
        return

    print("\nSerão gravadas 10 amostras de cada comando.")
    print("Total: 50 gravações.")
    print(f"Duração por gravação: {DURATION} segundos.")

    input("\nCarrega ENTER para começar...")

    total = 0

    try:
        for category in COMMANDS:

            print("\n" + "=" * 50)
            print(f"PRÓXIMO COMANDO: {category}")
            print("=" * 50)

            for number in range(1, SAMPLES_PER_COMMAND + 1):

                print(
                    f"\n{category} — "
                    f"Gravação {number}/{SAMPLES_PER_COMMAND}"
                )

                input("Carrega ENTER para gravar...")

                print("A GRAVAR...")
                audio = record_audio()

                save_recording(
                    audio,
                    participant_id,
                    session_id,
                    category,
                    number
                )

                total += 1

        print("\nRECOLHA DE COMANDOS CONCLUÍDA!")
        print(f"Total de gravações: {total}")

    except KeyboardInterrupt:
        print("\nRecolha interrompida.")
        print(f"Gravações guardadas: {total}")

    except Exception as error:
        print(f"\nErro: {error}")
        print(f"Gravações guardadas: {total}")


if __name__ == "__main__":
    main()
