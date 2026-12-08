from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.neighbors import KNeighborsClassifier
from common import carregar_treino, carregar_teste, guardar_predicoes

def main():
    X, y = carregar_treino()
    Xt, ids = carregar_teste()
    modelo = make_pipeline(StandardScaler(), KNeighborsClassifier(n_neighbors=5, weights="distance"))
    modelo.fit(X, y)
    guardar_predicoes("knn", modelo, Xt, ids)

if __name__ == "__main__":
    main()
