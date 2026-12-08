from sklearn.ensemble import RandomForestClassifier
from common import carregar_treino, carregar_teste, guardar_predicoes

def main():
    X, y = carregar_treino()
    Xt, ids = carregar_teste()
    modelo = RandomForestClassifier(n_estimators=400, class_weight="balanced", random_state=42, n_jobs=-1)
    modelo.fit(X, y)
    guardar_predicoes("random_forest", modelo, Xt, ids)

if __name__ == "__main__":
    main()
