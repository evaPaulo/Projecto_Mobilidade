/*
  MASTER - ESP32-WROOM-32 / ESP32 DevKit V1
  Recebe comandos pela Serial USB e transmite-os ao SLAVE por BLE.

  Biblioteca: ESP32 BLE Arduino (incluida no core ESP32 Arduino)
  Configurar SLAVE_MAC com o MAC BLE do slave.
*/

#include <Arduino.h>
#include <BLEDevice.h>
#include <BLEUtils.h>
#include <BLEScan.h>
#include <BLEAdvertisedDevice.h>
#include <BLEClient.h>
#include <BLERemoteCharacteristic.h>

// Substituir pelo MAC BLE apresentado pelo SLAVE no Monitor Serie.
// Exemplo: "AA:BB:CC:DD:EE:FF"
static const char* SLAVE_MAC = "34:5f:45:a8:6d:5a";

static BLEUUID SERVICE_UUID("7b8e0001-6a2f-4c91-9a31-4f2b8a6c0001");
static BLEUUID CHARACTERISTIC_UUID("7b8e0002-6a2f-4c91-9a31-4f2b8a6c0001");

static BLEClient* client = nullptr;
static BLERemoteCharacteristic* commandCharacteristic = nullptr;
static bool connected = false;
static unsigned long lastScanAttempt = 0;

bool connectToSlave() {
  Serial.println("A procurar o SLAVE por BLE...");

  BLEScan* scan = BLEDevice::getScan();
  scan->setActiveScan(true);
  BLEScanResults* results = scan->start(5, false);

  bool found = false;
  for (int i = 0; i < results->getCount(); i++) {
    BLEAdvertisedDevice device = results->getDevice(i);
    String address = device.getAddress().toString().c_str();
    address.toUpperCase();

    String target = String(SLAVE_MAC);
    target.toUpperCase();

    if (address == target) {
      Serial.print("SLAVE encontrado: ");
      Serial.println(address);
      found = true;
      break;
    }
  }
  scan->clearResults();

  if (!found) {
    Serial.println("SLAVE nao encontrado. Nova tentativa mais tarde.");
    return false;
  }

  BLEAddress slaveAddress(SLAVE_MAC);
  client = BLEDevice::createClient();

  if (!client->connect(slaveAddress)) {
    Serial.println("Falha ao estabelecer ligacao BLE.");
    return false;
  }

  BLERemoteService* service = client->getService(SERVICE_UUID);
  if (service == nullptr) {
    Serial.println("Servico BLE nao encontrado.");
    client->disconnect();
    return false;
  }

  commandCharacteristic = service->getCharacteristic(CHARACTERISTIC_UUID);
  if (commandCharacteristic == nullptr || !commandCharacteristic->canWrite()) {
    Serial.println("Caracteristica BLE de escrita nao encontrada.");
    client->disconnect();
    return false;
  }

  connected = true;
  Serial.println("Ligacao BLE estabelecida com o SLAVE.");
  return true;
}

void ensureConnection() {
  if (connected && client != nullptr && client->isConnected()) return;

  connected = false;
  commandCharacteristic = nullptr;

  if (millis() - lastScanAttempt < 3000) return;
  lastScanAttempt = millis();
  connectToSlave();
}

bool validCommand(const String& command) {
  return command == "FRENTE" ||
         command == "TRAS" ||
         command == "ESQUERDA" ||
         command == "DIREITA" ||
         command == "STOP" ||
         command == "COMANDO_NAO_DETETADO";
}

void setup() {
  Serial.begin(115200);
  delay(1000);

  Serial.println();
  Serial.println("MASTER BLE - ESP32 DevKit V1");
  Serial.println("A inicializar BLE...");

  BLEDevice::init("SVM_MASTER");
  Serial.println("BLE inicializado.");
}

void loop() {
  ensureConnection();

  if (Serial.available()) {
    String command = Serial.readStringUntil('\n');
    command.trim();
    command.toUpperCase();

    if (command.length() == 0) return;

    if (!validCommand(command)) {
      Serial.print("Comando Serial invalido: ");
      Serial.println(command);
      return;
    }

    Serial.print("Recebido do PC: ");
    Serial.println(command);

    ensureConnection();
    if (connected && commandCharacteristic != nullptr) {
      commandCharacteristic->writeValue(
      (uint8_t*)command.c_str(), command.length(), 
      true
      );

    Serial.println("Comando enviado por BLE.");
    } else {
      Serial.println("SLAVE desligado/indisponivel; comando nao enviado.");
    }
  }

  delay(10);
}
