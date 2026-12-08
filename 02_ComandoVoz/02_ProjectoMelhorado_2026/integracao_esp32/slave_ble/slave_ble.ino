/*
  SLAVE - ESP32-WROOM-32 / ESP32 DevKit V1
  Anuncia um servico BLE, recebe comandos e controla seis LEDs.
  Volta a anunciar automaticamente quando o MASTER se desliga.
*/

#include <Arduino.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>

static BLEUUID SERVICE_UUID("7b8e0001-6a2f-4c91-9a31-4f2b8a6c0001");
static BLEUUID CHARACTERISTIC_UUID("7b8e0002-6a2f-4c91-9a31-4f2b8a6c0001");

// GPIO definidos na tua montagem
const int LED_FRENTE = 18;
const int LED_TRAS = 22;
const int LED_ESQUERDA = 4;
const int LED_DIREITA = 19;
const int LED_STOP = 21;
const int LED_REJEICAO = 23;

void apagarTodos() {
  digitalWrite(LED_FRENTE, LOW);
  digitalWrite(LED_TRAS, LOW);
  digitalWrite(LED_ESQUERDA, LOW);
  digitalWrite(LED_DIREITA, LOW);
  digitalWrite(LED_STOP, LOW);
  digitalWrite(LED_REJEICAO, LOW);
}

void ativarComando(const String& command) {
  apagarTodos();

  if (command == "FRENTE") {
    digitalWrite(LED_FRENTE, HIGH);
  } else if (command == "TRAS") {
    digitalWrite(LED_TRAS, HIGH);
  } else if (command == "ESQUERDA") {
    digitalWrite(LED_ESQUERDA, HIGH);
  } else if (command == "DIREITA") {
    digitalWrite(LED_DIREITA, HIGH);
  } else if (command == "STOP") {
    digitalWrite(LED_STOP, HIGH);
  } else if (command == "COMANDO_NAO_DETETADO") {
    digitalWrite(LED_REJEICAO, HIGH);
  } else {
    Serial.print("Comando desconhecido: ");
    Serial.println(command);
    return;
  }
  
  delay(1000);
  Serial.print("Comando recebido e LED ativado: ");
  Serial.println(command);
}

class CommandCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* characteristic) override {
    String command = characteristic->getValue();

    if (command.length() == 0) return;

    command.trim();
    command.toUpperCase();

    ativarComando(command);
  }
};

// Quando o MASTER se desliga, o SLAVE volta a anunciar o serviço BLE.
class ServerCallbacks : public BLEServerCallbacks {
  void onConnect(BLEServer* server) override {
    Serial.println("MASTER ligado por BLE.");
  }

  void onDisconnect(BLEServer* server) override {
    Serial.println("MASTER desligado. A reiniciar advertising BLE...");
    server->startAdvertising();
    Serial.println("SLAVE novamente visivel para ligacoes BLE.");
  }
};

void setup() {
  Serial.begin(115200);

  pinMode(LED_FRENTE, OUTPUT);
  pinMode(LED_TRAS, OUTPUT);
  pinMode(LED_ESQUERDA, OUTPUT);
  pinMode(LED_DIREITA, OUTPUT);
  pinMode(LED_STOP, OUTPUT);
  pinMode(LED_REJEICAO, OUTPUT);
  apagarTodos();

  BLEDevice::init("SVM_SLAVE");

  // Imprime o endereco BLE para configurar SLAVE_MAC no MASTER.
  Serial.print("MAC BLE do SLAVE: ");
  Serial.println(BLEDevice::getAddress().toString().c_str());

  BLEServer* server = BLEDevice::createServer();
  server->setCallbacks(new ServerCallbacks());

  BLEService* service = server->createService(SERVICE_UUID);

  BLECharacteristic* characteristic = service->createCharacteristic(
    CHARACTERISTIC_UUID,
    BLECharacteristic::PROPERTY_WRITE |
    BLECharacteristic::PROPERTY_WRITE_NR
  );

  characteristic->setCallbacks(new CommandCallbacks());
  service->start();

  BLEAdvertising* advertising = BLEDevice::getAdvertising();
  advertising->addServiceUUID(SERVICE_UUID);
  advertising->setScanResponse(true);
  BLEDevice::startAdvertising();

  Serial.println("SLAVE pronto. A anunciar servico BLE.");
}

void loop() {
  delay(100);
}
