"""
Integra as gravações da pasta teste/ no dataset de treino.

Executar depois de terminar as avaliações:
    python incorporar_teste_no_dataset.py

Copia os WAV (não os move), cria uma nova sessão em audio/TESTE/ITERACAO_NN/
e regista os metadados em dataset.db.
"""

import csv
import re
import shutil
import sqlite3
import wave
from pathlib import Path

SAMPLE_RATE_ESPERADA = 16000
DURACAO_ESPERADA = 3.0
NUMERO_ESPERADO = 120

BASE_DIR = Path(__file__).resolve().parent
TEST_DIR = BASE_DIR / "teste"
TEST_AUDIO_DIR = TEST_DIR / "audio"
GABARITO_PATH = TEST_DIR / "gabarito.csv"

AUDIO_DIR = BASE_DIR / "audio"
DB_PATH = BASE_DIR / "dataset.db"

PARTICIPANT_ID = "TESTE"

COMANDOS = {"FRENTE", "TRAS", "ESQUERDA", "DIREITA", "STOP"}
REJEICOES = {"SILENCIO", "RUIDO", "PALAVRAS_ALEATORIAS"}
CLASSE_REJEICAO = "COMANDO_NAO_DETETADO"


def obter_nova_sessao():
    """Escolhe ITERACAO_01, ITERACAO_02, ... sem sobrescrever sessões."""
    pasta_participante = AUDIO_DIR / PARTICIPANT_ID
    pasta_participante.mkdir(parents=True, exist_ok=True)

    numeros = []
    for pasta in pasta_participante.iterdir():
        if pasta.is_dir():
            correspondencia = re.fullmatch(r"ITERACAO_(\d+)", pasta.name)
            if correspondencia:
                numeros.append(int(correspondencia.group(1)))

    numero = max(numeros, default=0) + 1
    return f"ITERACAO_{numero:02d}"


def ler_gabarito():
    if not GABARITO_PATH.is_file():
        raise FileNotFoundError(f"Não encontrei: {GABARITO_PATH}")
    if not TEST_AUDIO_DIR.is_dir():
        raise FileNotFoundError(f"Não encontrei: {TEST_AUDIO_DIR}")

    with GABARITO_PATH.open("r", newline="", encoding="utf-8-sig") as ficheiro:
        leitor = csv.DictReader(ficheiro)
        campos_obrigatorios = {
            "sample_id", "audio_file", "correct_class",
            "rejection_type", "recorded_at"
        }
        if not campos_obrigatorios.issubset(leitor.fieldnames or []):
            raise ValueError(
                "O gabarito não contém todas as colunas esperadas: "
                + ", ".join(sorted(campos_obrigatorios))
            )
        linhas = list(leitor)

    if len(linhas) != NUMERO_ESPERADO:
        raise ValueError(
            f"O gabarito tem {len(linhas)} registos; eram esperados "
            f"{NUMERO_ESPERADO}. Nada foi copiado."
        )

    ids = [linha["sample_id"].strip() for linha in linhas]
    if any(not sample_id for sample_id in ids) or len(ids) != len(set(ids)):
        raise ValueError("O gabarito contém IDs vazios ou repetidos.")

    return linhas


def validar_e_resolver_linha(linha):
    sample_id = linha["sample_id"].strip()
    classe = linha["correct_class"].strip()
    tipo_rejeicao = (linha.get("rejection_type") or "").strip()
    caminho_relativo = Path(linha["audio_file"].strip())

    # Só são aceites caminhos dentro de teste/audio.
    if caminho_relativo.is_absolute() or ".." in caminho_relativo.parts:
        raise ValueError(f"Caminho inválido no gabarito: {caminho_relativo}")

    caminho_origem = (BASE_DIR / caminho_relativo).resolve()
    if not caminho_origem.is_relative_to(TEST_AUDIO_DIR.resolve()):
        raise ValueError(f"O áudio não está dentro de teste/audio: {caminho_origem}")
    if not caminho_origem.is_file():
        raise FileNotFoundError(f"Falta o áudio do sample_id {sample_id}: {caminho_origem}")
    if caminho_origem.suffix.lower() != ".wav":
        raise ValueError(f"O ficheiro não é WAV: {caminho_origem}")

    if classe in COMANDOS:
        if tipo_rejeicao:
            raise ValueError(f"{sample_id}: um comando não deve ter rejection_type.")
        label = classe
        expected_output = classe
    elif classe == CLASSE_REJEICAO:
        if tipo_rejeicao not in REJEICOES:
            raise ValueError(
                f"{sample_id}: tipo de rejeição inválido: {tipo_rejeicao!r}"
            )
        label = tipo_rejeicao
        expected_output = CLASSE_REJEICAO
    else:
        raise ValueError(f"{sample_id}: classe desconhecida: {classe!r}")

    with wave.open(str(caminho_origem), "rb") as wav:
        canais = wav.getnchannels()
        sample_rate = wav.getframerate()
        frames = wav.getnframes()
        duracao = frames / sample_rate

    if canais != 1:
        raise ValueError(f"{sample_id}: áudio não é mono ({canais} canais).")
    if sample_rate != SAMPLE_RATE_ESPERADA:
        raise ValueError(f"{sample_id}: sample rate inesperada ({sample_rate} Hz).")
    if abs(duracao - DURACAO_ESPERADA) > 0.02:
        raise ValueError(f"{sample_id}: duração inesperada ({duracao:.3f} s).")

    return {
        "sample_id": sample_id,
        "source": caminho_origem,
        "label": label,
        "expected_output": expected_output,
        "timestamp": linha["recorded_at"].strip(),
        "sample_rate": sample_rate,
        "duration": duracao,
    }


def integrar():
    linhas = ler_gabarito()
    registos = [validar_e_resolver_linha(linha) for linha in linhas]

    if not DB_PATH.is_file():
        raise FileNotFoundError(
            f"Não encontrei {DB_PATH}. O dataset.db tem de existir antes da integração."
        )

    session_id = obter_nova_sessao()
    pasta_destino = AUDIO_DIR / PARTICIPANT_ID / session_id
    pasta_destino.mkdir(parents=True, exist_ok=False)

    # Verifica antecipadamente se algum ID já foi importado.
    with sqlite3.connect(DB_PATH) as ligacao:
        colunas = {
            coluna[1]
            for coluna in ligacao.execute("PRAGMA table_info(recordings)").fetchall()
        }
        obrigatorias = {
            "recording_id", "label", "participant_id", "session_id",
            "timestamp", "sample_rate", "duration", "audio_file",
            "expected_output"
        }
        if not obrigatorias.issubset(colunas):
            raise RuntimeError(
                "A tabela recordings não tem a estrutura esperada. "
                "Confirma o dataset.db."
            )

        ids_existentes = {
            linha[0]
            for linha in ligacao.execute(
                "SELECT recording_id FROM recordings WHERE recording_id IN "
                f"({','.join('?' for _ in registos)})",
                [r["sample_id"] for r in registos],
            ).fetchall()
        }
        if ids_existentes:
            raise RuntimeError(
                f"{len(ids_existentes)} gravação(ões) deste teste já existem "
                "na base de dados. Nada foi copiado."
            )

        destinos_criados = []
        try:
            ligacao.execute("BEGIN")
            for registo in registos:
                nome_destino = f'{registo["sample_id"]}.wav'
                destino = pasta_destino / nome_destino
                shutil.copy2(registo["source"], destino)
                destinos_criados.append(destino)

                caminho_db = destino.relative_to(BASE_DIR).as_posix()
                ligacao.execute(
                    """
                    INSERT INTO recordings (
                        recording_id, label, participant_id, session_id,
                        timestamp, sample_rate, duration, audio_file,
                        expected_output
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        registo["sample_id"],
                        registo["label"],
                        PARTICIPANT_ID,
                        session_id,
                        registo["timestamp"],
                        registo["sample_rate"],
                        registo["duration"],
                        caminho_db,
                        registo["expected_output"],
                    ),
                )
            ligacao.commit()
        except Exception:
            ligacao.rollback()
            for destino in destinos_criados:
                destino.unlink(missing_ok=True)
            try:
                pasta_destino.rmdir()
            except OSError:
                pass
            raise

    print("\nIntegração concluída.")
    print(f"Gravações copiadas: {len(registos)}")
    print(f"Nova sessão: {PARTICIPANT_ID}/{session_id}")
    print(f"Áudios copiados para: {pasta_destino}")
    print(f"Base de dados atualizada: {DB_PATH}")
    print("Os ficheiros originais em teste/ não foram alterados.")


if __name__ == "__main__":
    try:
        integrar()
    except Exception as erro:
        raise SystemExit(f"\nERRO: {erro}")
