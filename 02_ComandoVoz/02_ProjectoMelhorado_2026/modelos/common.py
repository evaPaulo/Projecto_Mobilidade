from pathlib import Path
import sqlite3
import numpy as np
import soundfile as sf
import librosa

ROOT = Path(__file__).resolve().parents[1]
DB_PATH = ROOT / "dataset.db"
TEST_AUDIO_DIR = ROOT / "teste" / "audio"
OUTPUT_ROOT = ROOT / "avaliacoes"

CLASSES = [
    "FRENTE", "TRAS", "ESQUERDA", "DIREITA", "STOP",
    "COMANDO_NAO_DETETADO"
]
REJEICAO_LABELS = {
    "SILENCIO", "SILENCE", "RUIDO", "RUIDOS", "NOISE",
    "PALAVRAS_ALEATORIAS", "PALAVRAS_ALEATÓRIAS",
    "PALAVRA_ALEATORIA", "OUTRAS_PALAVRAS", "NAO_COMANDO",
    "NÃO_COMANDO", "COMANDO_NAO_DETETADO", "COMANDO_NÃO_DETETADO"
}
ALIASES = {
    "ATRAS": "TRAS",
    "TRÁS": "TRAS",
    "FRENTE": "FRENTE",
    "ESQUERDA": "ESQUERDA",
    "DIREITA": "DIREITA",
    "STOP": "STOP",
    "COMANDO_NÃO_DETETADO": "COMANDO_NAO_DETETADO",
    "COMANDO_NAO_DETETADO": "COMANDO_NAO_DETETADO",
}

def normalizar_classe(label, expected=None):
    valor = (expected or label or "").strip().upper()
    if valor in ALIASES:
        return ALIASES[valor]
    if valor in REJEICAO_LABELS:
        return "COMANDO_NAO_DETETADO"
    if valor in CLASSES:
        return valor
    # Se expected_output existir mas não for uma das classes finais,
    # tenta também a etiqueta original.
    original = (label or "").strip().upper()
    if original in ALIASES:
        return ALIASES[original]
    if original in REJEICAO_LABELS:
        return "COMANDO_NAO_DETETADO"
    if original in CLASSES:
        return original
    return None

def extrair_caracteristicas(audio, sr):
    """Extrai um vetor fixo de MFCC e características espectrais."""
    y = np.asarray(audio, dtype=np.float32).reshape(-1)
    if len(y) == 0:
        raise ValueError("Áudio vazio.")
    if sr != 16000:
        y = librosa.resample(y, orig_sr=sr, target_sr=16000)
        sr = 16000

    alvo = 16000 * 3
    if len(y) < alvo:
        y = np.pad(y, (0, alvo - len(y)))
    elif len(y) > alvo:
        y = y[:alvo]

    mfcc = librosa.feature.mfcc(y=y, sr=sr, n_mfcc=20)
    delta = librosa.feature.delta(mfcc)
    centroid = librosa.feature.spectral_centroid(y=y, sr=sr)
    bandwidth = librosa.feature.spectral_bandwidth(y=y, sr=sr)
    rolloff = librosa.feature.spectral_rolloff(y=y, sr=sr)
    zcr = librosa.feature.zero_crossing_rate(y)
    rms = librosa.feature.rms(y=y)
    chroma = librosa.feature.chroma_stft(y=y, sr=sr)

    partes = [
        np.mean(mfcc, axis=1), np.std(mfcc, axis=1),
        np.mean(delta, axis=1), np.std(delta, axis=1),
        np.mean(centroid, axis=1), np.std(centroid, axis=1),
        np.mean(bandwidth, axis=1), np.std(bandwidth, axis=1),
        np.mean(rolloff, axis=1), np.std(rolloff, axis=1),
        np.mean(zcr, axis=1), np.std(zcr, axis=1),
        np.mean(rms, axis=1), np.std(rms, axis=1),
        np.mean(chroma, axis=1), np.std(chroma, axis=1),
    ]
    return np.concatenate(partes).astype(np.float32)

def carregar_treino():
    if not DB_PATH.exists():
        raise FileNotFoundError(f"Não encontrei a base de treino: {DB_PATH}")

    with sqlite3.connect(DB_PATH) as con:
        cur = con.cursor()
        cur.execute("PRAGMA table_info(recordings)")
        colunas = {r[1] for r in cur.fetchall()}
        obrigatorias = {"label", "audio_file"}
        if not obrigatorias.issubset(colunas):
            raise RuntimeError("A tabela recordings tem de conter label e audio_file.")

        campos = ["label", "audio_file"]
        if "expected_output" in colunas:
            campos.append("expected_output")
        query = "SELECT " + ", ".join(campos) + " FROM recordings"
        rows = cur.execute(query).fetchall()

    X, y = [], []
    ignorados = 0
    for row in rows:
        label, audio_file = row[0], row[1]
        expected = row[2] if len(row) > 2 else None
        classe = normalizar_classe(label, expected)
        if classe is None:
            ignorados += 1
            continue
        caminho = Path(audio_file)
        if not caminho.is_absolute():
            caminho = ROOT / caminho
        if not caminho.exists():
            ignorados += 1
            continue
        try:
            audio, sr = sf.read(caminho, dtype="float32")
            if audio.ndim > 1:
                audio = np.mean(audio, axis=1)
            X.append(extrair_caracteristicas(audio, sr))
            y.append(classe)
        except Exception as exc:
            print(f"Aviso: não foi possível ler {caminho}: {exc}")
            ignorados += 1

    if not X:
        raise RuntimeError("Não foram encontrados áudios de treino válidos.")
    ausentes = set(CLASSES) - set(y)
    if ausentes:
        raise RuntimeError(
            "Faltam classes na base de treino: " + ", ".join(sorted(ausentes))
            + ". Confirma as etiquetas e o expected_output na dataset.db."
        )
    print(f"Treino: {len(X)} gravações; ignoradas: {ignorados}.")
    return np.vstack(X), np.asarray(y)

def carregar_teste():
    if not TEST_AUDIO_DIR.exists():
        raise FileNotFoundError(f"Não encontrei {TEST_AUDIO_DIR}. Executa primeiro gravar_testes.py.")
    ficheiros = sorted(TEST_AUDIO_DIR.glob("*.wav"))
    if not ficheiros:
        raise RuntimeError("Não existem WAV na pasta teste/audio.")

    X, ids = [], []
    for caminho in ficheiros:
        audio, sr = sf.read(caminho, dtype="float32")
        if audio.ndim > 1:
            audio = np.mean(audio, axis=1)
        X.append(extrair_caracteristicas(audio, sr))
        ids.append(caminho.stem)
    print(f"Teste cego: {len(X)} gravações. O gabarito não foi consultado.")
    return np.vstack(X), ids


def guardar_predicoes(nome_modelo, modelo, Xt, ids):
    import csv
    import time
    pasta = OUTPUT_ROOT / nome_modelo
    pasta.mkdir(parents=True, exist_ok=True)
    destino = pasta / "predicoes.csv"

    classes = list(modelo.classes_) if hasattr(modelo, "classes_") else list(modelo[-1].classes_)
    inicio = time.perf_counter()
    probabilidades = modelo.predict_proba(Xt)
    duracao = time.perf_counter() - inicio
    previsoes = [classes[i] for i in np.argmax(probabilidades, axis=1)]
    tempos = duracao / max(len(ids), 1)

    with destino.open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=[
            "sample_id", "predicted_class", "confidence", "inference_seconds"
        ])
        writer.writeheader()
        for sid, pred, probs in zip(ids, previsoes, probabilidades):
            writer.writerow({
                "sample_id": sid,
                "predicted_class": pred,
                "confidence": f"{float(np.max(probs)):.6f}",
                "inference_seconds": f"{tempos:.8f}"
            })
    print(f"Previsões guardadas em: {destino}")
    print("Este programa não abriu nem consultou teste/gabarito.csv.")
