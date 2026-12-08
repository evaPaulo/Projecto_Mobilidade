from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.svm import SVC
from common import carregar_treino, carregar_teste, guardar_predicoes

def main():
    X, y = carregar_treino()
    Xt, ids = carregar_teste()
    modelo = make_pipeline(StandardScaler(), SVC(kernel="rbf", C=10, gamma="scale", probability=True, random_state=42))
    modelo.fit(X, y)
    guardar_predicoes("svm", modelo, Xt, ids)

if __name__ == "__main__":
    main()
