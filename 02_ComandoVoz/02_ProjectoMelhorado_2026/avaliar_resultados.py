from pathlib import Path
import csv
import sys
import numpy as np
import matplotlib.pyplot as plt
from sklearn.metrics import (
    accuracy_score, precision_recall_fscore_support,
    classification_report, confusion_matrix
)

ROOT = Path(__file__).resolve().parent
GABARITO = ROOT / "teste" / "gabarito.csv"
AVALIACOES = ROOT / "avaliacoes"
MODELOS = ["knn", "svm", "random_forest", "extra_trees", "mlp"]
CLASSES = ["FRENTE", "TRAS", "ESQUERDA", "DIREITA", "STOP", "COMANDO_NAO_DETETADO"]
COMANDOS = set(CLASSES) - {"COMANDO_NAO_DETETADO"}
REJEICAO = "COMANDO_NAO_DETETADO"

def ler_csv(caminho):
    with caminho.open("r", newline="", encoding="utf-8-sig") as f:
        return list(csv.DictReader(f))

def avaliar_um(nome, verdade, previsoes):
    y_true = [verdade[k] for k in sorted(verdade)]
    y_pred = [previsoes[k] for k in sorted(verdade)]
    acc = accuracy_score(y_true, y_pred)
    p, r, f1, _ = precision_recall_fscore_support(
        y_true, y_pred, labels=CLASSES, zero_division=0
    )
    cm = confusion_matrix(y_true, y_pred, labels=CLASSES)

    total_rejeicao = sum(v == REJEICAO for v in y_true)
    falsos_aceites = sum(
        y_true[i] == REJEICAO and y_pred[i] != REJEICAO
        for i in range(len(y_true))
    )
    total_comandos = sum(v in COMANDOS for v in y_true)
    falsas_rejeicoes = sum(
        y_true[i] in COMANDOS and y_pred[i] == REJEICAO
        for i in range(len(y_true))
    )
    taxa_falso_aceite = falsos_aceites / total_rejeicao if total_rejeicao else 0
    taxa_falsa_rejeicao = falsas_rejeicoes / total_comandos if total_comandos else 0

    pasta = AVALIACOES / nome
    pasta.mkdir(parents=True, exist_ok=True)
    (pasta / "relatorio.txt").write_text(
        classification_report(y_true, y_pred, labels=CLASSES, zero_division=0)
        + f"\nAccuracy: {acc:.4f}"
        + f"\nTaxa de falso aceite (rejeição classificada como comando): {taxa_falso_aceite:.4f}"
        + f"\nTaxa de falsa rejeição (comando classificado como não detetado): {taxa_falsa_rejeicao:.4f}\n",
        encoding="utf-8"
    )

    fig, ax = plt.subplots(figsize=(9, 7))
    im = ax.imshow(cm)
    ax.set(
        xticks=np.arange(len(CLASSES)), yticks=np.arange(len(CLASSES)),
        xticklabels=CLASSES, yticklabels=CLASSES,
        xlabel="Classe prevista", ylabel="Classe real",
        title=f"Matriz de confusão — {nome}"
    )
    plt.setp(ax.get_xticklabels(), rotation=35, ha="right")
    for i in range(cm.shape[0]):
        for j in range(cm.shape[1]):
            ax.text(j, i, str(cm[i, j]), ha="center", va="center")
    fig.colorbar(im, ax=ax)
    fig.tight_layout()
    fig.savefig(pasta / "matriz_confusao.png", dpi=160)
    plt.close(fig)

    return {
        "modelo": nome,
        "accuracy": acc,
        "precision_macro": float(np.mean(p)),
        "recall_macro": float(np.mean(r)),
        "f1_macro": float(np.mean(f1)),
        "taxa_falso_aceite": taxa_falso_aceite,
        "taxa_falsa_rejeicao": taxa_falsa_rejeicao,
        "n_testes": len(y_true)
    }

def main():
    if not GABARITO.exists():
        raise SystemExit("Não encontrei teste/gabarito.csv. Grava primeiro os testes.")
    linhas = ler_csv(GABARITO)
    verdade = {r["sample_id"]: r["correct_class"] for r in linhas}
    if not verdade:
        raise SystemExit("O gabarito está vazio.")

    resultados = []
    for nome in MODELOS:
        ficheiro = AVALIACOES / nome / "predicoes.csv"
        if not ficheiro.exists():
            print(f"Aviso: falta {ficheiro}; modelo ignorado.")
            continue
        linhas_pred = ler_csv(ficheiro)
        previsoes = {r["sample_id"]: r["predicted_class"] for r in linhas_pred}
        if set(previsoes) != set(verdade):
            faltam = len(set(verdade) - set(previsoes))
            extras = len(set(previsoes) - set(verdade))
            print(f"Aviso: {nome}: conjunto de testes diferente (em falta={faltam}, extra={extras}); ignorado.")
            continue
        resultados.append(avaliar_um(nome, verdade, previsoes))

    if not resultados:
        raise SystemExit("Não há previsões completas para comparar.")

    campos = list(resultados[0].keys())
    with (AVALIACOES / "comparacao_modelos.csv").open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=campos)
        writer.writeheader()
        writer.writerows(resultados)

    with (AVALIACOES / "comparacao_modelos.txt").open("w", encoding="utf-8") as f:
        f.write("COMPARAÇÃO DOS MODELOS\n\n")
        f.write(f"{'Modelo':<18} {'Accuracy':>9} {'F1 macro':>9} {'Falso aceite':>13} {'Falsa rejeição':>16}\n")
        for r in sorted(resultados, key=lambda x: x["f1_macro"], reverse=True):
            f.write(
                f"{r['modelo']:<18} {r['accuracy']:>9.3f} {r['f1_macro']:>9.3f} "
                f"{r['taxa_falso_aceite']:>13.3f} {r['taxa_falsa_rejeicao']:>16.3f}\n"
            )

    nomes = [r["modelo"] for r in resultados]
    f1s = [r["f1_macro"] for r in resultados]
    fig, ax = plt.subplots(figsize=(9, 5))
    ax.bar(nomes, f1s)
    ax.set_ylim(0, 1)
    ax.set_ylabel("F1 macro")
    ax.set_title("Comparação dos modelos — F1 macro")
    ax.tick_params(axis="x", rotation=20)
    fig.tight_layout()
    fig.savefig(AVALIACOES / "comparacao_f1_macro.png", dpi=160)
    plt.close(fig)

    print("\nComparação concluída.")
    print(AVALIACOES / "comparacao_modelos.txt")
    print((AVALIACOES / "comparacao_f1_macro.png"))

if __name__ == "__main__":
    main()
