from pathlib import Path

import joblib
import numpy as np
import sounddevice as sd
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.svm import SVC

from common import ROOT, carregar_treino, extrair_caracteristicas


# Configuração da captura e da decisão
SAMPLE_RATE = 16000
DURATION = 3
CHANNELS = 1
LIMITE_CONFIANCA = 0.75

# O modelo fica guardado aqui depois da primeira execução
MODEL_DIR = ROOT / "avaliacoes" / "svm"
MODEL_PATH = MODEL_DIR / "modelo_svm.joblib"


def carregar_ou_treinar_modelo():
    """Carrega o SVM guardado; se ainda não existir, treina-o uma vez e guarda-o."""
    if MODEL_PATH.exists():
        print(f"A carregar modelo SVM: {MODEL_PATH}")
        return joblib.load(MODEL_PATH)

    print("Ainda não existe um modelo SVM guardado.")
    print("A carregar os dados de treino e a treinar o SVM...")

    X, y = carregar_treino()

    modelo = Pipeline([
        ("scaler", StandardScaler()),
        ("svm", SVC(
            kernel="rbf",
            C=10,
            gamma="scale",
            probability=True,
            random_state=42
        ))
    ])

    modelo.fit(X, y)

    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    joblib.dump(modelo, MODEL_PATH)

    print(f"Modelo treinado e guardado em: {MODEL_PATH}")
    return modelo


def gravar_audio():
    """Grava três segundos de áudio do microfone, em mono a 16 kHz."""
    print(f"\nA gravar durante {DURATION} segundos...")

    audio = sd.rec(
        int(DURATION * SAMPLE_RATE),
        samplerate=SAMPLE_RATE,
        channels=CHANNELS,
        dtype="float32"
    )
    sd.wait()

    return audio.flatten()


def reconhecer(modelo, audio):
    """Extrai características, classifica e aplica o limite de confiança."""
    caracteristicas = extrair_caracteristicas(audio, SAMPLE_RATE)
    X = np.asarray(caracteristicas, dtype=np.float32).reshape(1, -1)

    probabilidades = modelo.predict_proba(X)[0]
    indice = int(np.argmax(probabilidades))

    classe_prevista = str(modelo.classes_[indice])
    confianca = float(probabilidades[indice])

    if (
        classe_prevista != "COMANDO_NAO_DETETADO"
        and confianca < LIMITE_CONFIANCA
    ):
        resultado_final = "COMANDO_NAO_DETETADO"
    else:
        resultado_final = classe_prevista

    return classe_prevista, confianca, resultado_final


def main():
    print("=" * 46)
    print("       RECONHECIMENTO DE COMANDOS")
    print("=" * 46)
    print(f"Limite de confiança: {LIMITE_CONFIANCA:.0%}")
    print(f"Gravação: {DURATION} segundos | {SAMPLE_RATE} Hz | mono")

    try:
        modelo = carregar_ou_treinar_modelo()
    except Exception as erro:
        print(f"\nNão foi possível carregar/treinar o SVM: {erro}")
        return

    print("\nModelo pronto.")
    print("\nENTER = nova gravação | Q = sair")

    while True:
        opcao = input("\nÀ espera de comando: ").strip().lower()

        if opcao == "q":
            print("Reconhecimento terminado.")
            break

        if opcao != "":
            print("Opção não reconhecida. Carrega ENTER para gravar ou Q para sair.")
            continue

        try:
            audio = gravar_audio()
            print("A analisar áudio...")

            classe, confianca, resultado = reconhecer(modelo, audio)

            print("\n---------- RESULTADO ----------")
            print(f"Previsão original: {classe}")
            print(f"Confiança:         {confianca:.1%}")
            print(f"Resultado final:   {resultado}")
            print("-------------------------------")

        except Exception as erro:
            print(f"\nErro durante a gravação ou classificação: {erro}")


if __name__ == "__main__":
    main()
