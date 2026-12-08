"""
Analisa limites de confiança para o SVM sem voltar a treinar nem gravar áudio.

Executar na pasta principal do projeto, onde existem:
    teste/gabarito.csv
    avaliacoes/svm/predicoes.csv

Exemplo:
    python analisar_limite_confianca.py

Regra testada:
- Se o SVM prever COMANDO_NAO_DETETADO, mantém essa previsão.
- Se prever um comando com confiança inferior ao limite, troca a previsão
  para COMANDO_NAO_DETETADO.
- Caso contrário, mantém o comando previsto.

Os resultados são guardados em:
    avaliacoes/svm/analise_limites_confianca.csv
    avaliacoes/svm/analise_limites_confianca.txt
    avaliacoes/svm/analise_limites_confianca.png
"""

import csv
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
from sklearn.metrics import accuracy_score, precision_recall_fscore_support

ROOT = Path(__file__).resolve().parent
GABARITO_PATH = ROOT / "teste" / "gabarito.csv"
PREDICOES_PATH = ROOT / "avaliacoes" / "svm" / "predicoes.csv"
OUTPUT_DIR = ROOT / "avaliacoes" / "svm"

CLASSES = [
    "FRENTE",
    "TRAS",
    "ESQUERDA",
    "DIREITA",
    "STOP",
    "COMANDO_NAO_DETETADO",
]
COMANDOS = set(CLASSES) - {"COMANDO_NAO_DETETADO"}
REJEICAO = "COMANDO_NAO_DETETADO"

# Inclui 0.00 como referência: comportamento original do SVM, sem limite.
LIMITES = [0.00] + [round(x, 2) for x in np.arange(0.50, 1.00, 0.05)]


def ler_csv(caminho):
    if not caminho.is_file():
        raise FileNotFoundError(f"Não encontrei o ficheiro: {caminho}")
    with caminho.open("r", newline="", encoding="utf-8-sig") as ficheiro:
        return list(csv.DictReader(ficheiro))


def carregar_dados():
    linhas_gabarito = ler_csv(GABARITO_PATH)
    linhas_predicoes = ler_csv(PREDICOES_PATH)

    verdade = {}
    for linha in linhas_gabarito:
        sample_id = linha["sample_id"].strip()
        classe = linha["correct_class"].strip().upper()
        if not sample_id or sample_id in verdade:
            raise ValueError("O gabarito tem IDs vazios ou repetidos.")
        if classe not in CLASSES:
            raise ValueError(
                f"Classe desconhecida no gabarito: {classe!r} (ID {sample_id})"
            )
        verdade[sample_id] = classe

    predicoes = {}
    for linha in linhas_predicoes:
        sample_id = linha["sample_id"].strip()
        classe = linha["predicted_class"].strip().upper()
        if not sample_id or sample_id in predicoes:
            raise ValueError("O CSV de previsões tem IDs vazios ou repetidos.")
        if classe not in CLASSES:
            raise ValueError(
                f"Classe desconhecida nas previsões: {classe!r} (ID {sample_id})"
            )
        try:
            confianca = float(linha["confidence"])
        except (KeyError, ValueError):
            raise ValueError(f"Confiança inválida para o ID {sample_id}.")
        if not 0.0 <= confianca <= 1.0:
            raise ValueError(
                f"Confiança fora do intervalo 0..1 para o ID {sample_id}."
            )
        predicoes[sample_id] = (classe, confianca)

    if set(verdade) != set(predicoes):
        em_falta = len(set(verdade) - set(predicoes))
        a_mais = len(set(predicoes) - set(verdade))
        raise ValueError(
            "O gabarito e as previsões não correspondem: "
            f"{em_falta} previsões em falta; {a_mais} IDs extra."
        )

    ids = sorted(verdade)
    return (
        [verdade[sid] for sid in ids],
        [predicoes[sid][0] for sid in ids],
        [predicoes[sid][1] for sid in ids],
    )


def avaliar_limite(y_true, previsoes_originais, confiancas, limite):
    previsoes_finais = []
    for classe, confianca in zip(previsoes_originais, confiancas):
        if classe in COMANDOS and confianca < limite:
            previsoes_finais.append(REJEICAO)
        else:
            previsoes_finais.append(classe)

    accuracy = accuracy_score(y_true, previsoes_finais)
    _, _, f1, _ = precision_recall_fscore_support(
        y_true, previsoes_finais, labels=CLASSES, zero_division=0
    )
    f1_macro = float(np.mean(f1))

    total_rejeicoes = sum(classe == REJEICAO for classe in y_true)
    total_comandos = sum(classe in COMANDOS for classe in y_true)

    falsos_aceites = sum(
        real == REJEICAO and previsto != REJEICAO
        for real, previsto in zip(y_true, previsoes_finais)
    )
    falsas_rejeicoes = sum(
        real in COMANDOS and previsto == REJEICAO
        for real, previsto in zip(y_true, previsoes_finais)
    )

    taxa_falso_aceite = (
        falsos_aceites / total_rejeicoes if total_rejeicoes else 0.0
    )
    taxa_falsa_rejeicao = (
        falsas_rejeicoes / total_comandos if total_comandos else 0.0
    )

    comandos_bloqueados = sum(
        original in COMANDOS and final == REJEICAO
        for original, final in zip(previsoes_originais, previsoes_finais)
    )

    return {
        "limite_confianca": limite,
        "accuracy": accuracy,
        "f1_macro": f1_macro,
        "taxa_falso_aceite": taxa_falso_aceite,
        "taxa_falsa_rejeicao": taxa_falsa_rejeicao,
        "comandos_bloqueados": comandos_bloqueados,
        "falsos_aceites": falsos_aceites,
        "falsas_rejeicoes": falsas_rejeicoes,
    }


def main():
    y_true, previsoes, confiancas = carregar_dados()
    resultados = [
        avaliar_limite(y_true, previsoes, confiancas, limite)
        for limite in LIMITES
    ]

    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    csv_saida = OUTPUT_DIR / "analise_limites_confianca.csv"
    txt_saida = OUTPUT_DIR / "analise_limites_confianca.txt"
    png_saida = OUTPUT_DIR / "analise_limites_confianca.png"

    campos = list(resultados[0].keys())
    with csv_saida.open("w", newline="", encoding="utf-8-sig") as ficheiro:
        escritor = csv.DictWriter(ficheiro, fieldnames=campos)
        escritor.writeheader()
        escritor.writerows(resultados)

    linhas = [
        "ANÁLISE DO LIMITE DE CONFIANÇA — SVM",
        "",
        f"Gravações avaliadas: {len(y_true)}",
        "Regra: previsões de comando abaixo do limite passam a COMANDO_NAO_DETETADO.",
        "",
        (
            f"{'Limite':>8} {'Accuracy':>10} {'F1 macro':>10} "
            f"{'Falso aceite':>14} {'Falsa rejeição':>16} {'Bloqueados':>12}"
        ),
        "-" * 76,
    ]
    for r in resultados:
        linhas.append(
            f"{r['limite_confianca']:>7.0%} "
            f"{r['accuracy']:>10.3f} "
            f"{r['f1_macro']:>10.3f} "
            f"{r['taxa_falso_aceite']:>13.1%} "
            f"{r['taxa_falsa_rejeicao']:>15.1%} "
            f"{r['comandos_bloqueados']:>12d}"
        )

    melhor_f1 = max(resultados, key=lambda r: r["f1_macro"])
    menor_falso_aceite = min(resultados, key=lambda r: r["taxa_falso_aceite"])
    linhas += [
        "",
        f"Melhor F1 macro: limite {melhor_f1['limite_confianca']:.0%} "
        f"(F1={melhor_f1['f1_macro']:.3f}, "
        f"falso aceite={melhor_f1['taxa_falso_aceite']:.1%}, "
        f"falsa rejeição={melhor_f1['taxa_falsa_rejeicao']:.1%}).",
        f"Menor falso aceite: limite {menor_falso_aceite['limite_confianca']:.0%} "
        f"(falso aceite={menor_falso_aceite['taxa_falso_aceite']:.1%}, "
        f"falsa rejeição={menor_falso_aceite['taxa_falsa_rejeicao']:.1%}).",
        "",
        "Nota: a confiança do SVM é uma estimativa do modelo, não uma garantia "
        "de que a previsão esteja correta.",
        "O limite é escolhido com base neste conjunto de teste; o desempenho "
        "medido aqui é exploratório e pode ser otimista após o ajuste.",
    ]
    txt_saida.write_text("\n".join(linhas) + "\n", encoding="utf-8")

    limites = [r["limite_confianca"] for r in resultados]
    fig, ax = plt.subplots(figsize=(10, 6))
    ax.plot(limites, [r["f1_macro"] for r in resultados], marker="o", label="F1 macro")
    ax.plot(
        limites,
        [r["taxa_falso_aceite"] for r in resultados],
        marker="o",
        label="Taxa de falso aceite",
    )
    ax.plot(
        limites,
        [r["taxa_falsa_rejeicao"] for r in resultados],
        marker="o",
        label="Taxa de falsa rejeição",
    )
    ax.set_xlabel("Limite mínimo de confiança")
    ax.set_ylabel("Métrica")
    ax.set_ylim(0, 1)
    ax.set_xticks(limites)
    ax.set_xticklabels([f"{x:.0%}" for x in limites], rotation=45)
    ax.set_title("SVM — efeito do limite de confiança")
    ax.grid(True, alpha=0.3)
    ax.legend()
    fig.tight_layout()
    fig.savefig(png_saida, dpi=160)
    plt.close(fig)

    print("\n".join(linhas))
    print(f"\nCSV: {csv_saida}")
    print(f"Relatório: {txt_saida}")
    print(f"Gráfico: {png_saida}")


if __name__ == "__main__":
    try:
        main()
    except Exception as erro:
        raise SystemExit(f"\nERRO: {erro}")
