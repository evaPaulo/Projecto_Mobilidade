from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.neural_network import MLPClassifier
from common import carregar_treino, carregar_teste, guardar_predicoes

def main():
    X, y = carregar_treino()
    Xt, ids = carregar_teste()
    modelo = make_pipeline(
        StandardScaler(),
        MLPClassifier(hidden_layer_sizes=(128, 64), activation="relu",
                      max_iter=600, early_stopping=True, random_state=42)
    )
    modelo.fit(X, y)
    guardar_predicoes("mlp", modelo, Xt, ids)

if __name__ == "__main__":
    main()
