#include <SPI.h>
#include <MFRC522.h>
#include <BleKeyboard.h> // Librería para emular teclado Bluetooth

#define RST_PIN 22    // Pin de Reset del MFRC522
#define SS_PIN  21    // Pin SDA/SS del MFRC522
#define LED_PIN 5     // Pin para el LED

MFRC522 mfrc522(SS_PIN, RST_PIN);  
// Nombre anunciado por el teclado Bluetooth.
BleKeyboard bleKeyboard("Lector RFID Anakin", "Anakin Super", 100);

void setup() {
  Serial.begin(115200);
  pinMode(LED_PIN, OUTPUT);  
  digitalWrite(LED_PIN, LOW); 

  SPI.begin(18, 19, 23, SS_PIN);
  mfrc522.PCD_Init();
  
  // Iniciamos el Bluetooth
  bleKeyboard.begin();

  Serial.println("MFRC522 detectado correctamente.");
  Serial.println("ESP32_RFID_READER_READY");
  Serial.println("Esperando conexión Bluetooth...");
}

void loop() {
  // Si no hay tarjeta o no se puede leer, no hacemos nada
  if (!mfrc522.PICC_IsNewCardPresent() || !mfrc522.PICC_ReadCardSerial()) {
    return;
  }

  // 1. Extraemos el código de la tarjeta y lo guardamos en un String
  String rfidString = "";
  for (byte i = 0; i < mfrc522.uid.size; i++) {
    if (mfrc522.uid.uidByte[i] < 0x10) rfidString += "0";
    rfidString += String(mfrc522.uid.uidByte[i], HEX);
  }
  
  // Lo pasamos a mayúsculas para estandarizar en la Base de Datos
  rfidString.toUpperCase(); 
  
  Serial.println("Tarjeta leída: " + rfidString);

  // 2. Si la PC está conectada por Bluetooth, "tecleamos" el código
  if (bleKeyboard.isConnected()) {
    digitalWrite(LED_PIN, HIGH); // Encendemos LED de éxito
    
    bleKeyboard.print(rfidString); // Escribe el código en la pantalla
    delay(50);
    bleKeyboard.write(KEY_RETURN); // Confirma la lectura en el formulario.
    
    delay(500); // Mantenemos el LED encendido medio segundo
    digitalWrite(LED_PIN, LOW);
  } else {
    Serial.println("Error: El ESP32 no está conectado por Bluetooth a la PC.");
    // Parpadeo rápido para indicar error de conexión
    for(int i=0; i<3; i++){
      digitalWrite(LED_PIN, HIGH); delay(100);
      digitalWrite(LED_PIN, LOW); delay(100);
    }
  }

  // Terminamos comunicación con la tarjeta actual para evitar lecturas dobles rápidas
  mfrc522.PICC_HaltA();
  mfrc522.PCD_StopCrypto1();

  delay(1000); // Espera 1 segundo antes de permitir escanear otra tarjeta
}