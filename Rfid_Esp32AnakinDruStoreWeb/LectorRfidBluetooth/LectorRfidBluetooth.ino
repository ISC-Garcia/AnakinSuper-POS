#include <SPI.h>
#include <MFRC522.h>
#include <BleKeyboard.h> // Librería para emular teclado Bluetooth

#define RST_PIN 22
#define SS_PIN  21
#define LED_PIN 5

MFRC522 mfrc522(SS_PIN, RST_PIN);  
BleKeyboard bleKeyboard("Lector RFID Anakin", "Anakin Super", 100);

void setup() {
  Serial.begin(115200);
  pinMode(LED_PIN, OUTPUT);  
  digitalWrite(LED_PIN, LOW); 

  SPI.begin(18, 19, 23, SS_PIN);
  mfrc522.PCD_Init();
  
  bleKeyboard.begin();

  Serial.println("MFRC522 detectado correctamente.");
  Serial.println("Esperando conexión Bluetooth...");
}

void loop() {
  if (!mfrc522.PICC_IsNewCardPresent() || !mfrc522.PICC_ReadCardSerial()) {
    return;
  }

  String rfidString = "";
  for (byte i = 0; i < mfrc522.uid.size; i++) {
    if (mfrc522.uid.uidByte[i] < 0x10) rfidString += "0";
    rfidString += String(mfrc522.uid.uidByte[i], HEX);
  }
  
  rfidString.toUpperCase(); 
  Serial.println("Tarjeta leída: " + rfidString);

  if (bleKeyboard.isConnected()) {
    digitalWrite(LED_PIN, HIGH); 
    
    bleKeyboard.print(rfidString); 
    delay(50);
    bleKeyboard.write(KEY_RETURN); 
    
    delay(500); 
    digitalWrite(LED_PIN, LOW);
  } else {
    Serial.println("Error: El ESP32 no está conectado por Bluetooth a la PC.");
    // Parpadeo de error
    for(int i=0; i<3; i++){
      digitalWrite(LED_PIN, HIGH); delay(100);
      digitalWrite(LED_PIN, LOW); delay(100);
    }
  }

  mfrc522.PICC_HaltA();
  mfrc522.PCD_StopCrypto1();
  delay(1000); 
}