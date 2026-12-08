#include <NewPing.h>
#include <AFMotor.h>
//motores
AF_DCMotor motor1(1); //esquerda
AF_DCMotor motor2(2); //direita

//velocidades;
int velocidade=0;

//nome das funcoes: f_remote_read ; f_fotodiodo ; f_ultrasom ; f_move_forward ; f_move_backward ; f_move_right ; f_move_left ; f_set_velocidades ; f_stop

//infravermelho

char text[5];
boolean nec_ok = 0;
byte  i, nec_state = 0, command, inv_command;
unsigned int address;
unsigned long nec_code;

//ultrasom
#define TRIGGER_PIN  12  // trigger pin ultrasom
#define ECHO_PIN     11  // echo pin ultrasom
#define MAX_DISTANCE 200 // max distance(cm)... max 400-500
NewPing sonar(TRIGGER_PIN, ECHO_PIN, MAX_DISTANCE); // setup dos pins e da max distance

//fotodiode pins
int photodiodePin = A4;
int photodiodePin2= A5;

//--------------------------------------------------------------------------------------------
//FUNCAO CONTROLO REMOTO
void f_remote_read() {                             
unsigned int timer_value;
  if(nec_state != 0){
    timer_value = TCNT1;                         // Store Timer1 value
    TCNT1 = 0;                                   // Reset Timer1
  }
  switch(nec_state){
   case 0 :                                      // Start receiving IR data (we're at the beginning of 9ms pulse)
    TCNT1  = 0;                                  // Reset Timer1
    TCCR1B = 2;                                  // Enable Timer1 module with 1/8 prescaler ( 2 ticks every 1 us)
    nec_state = 1;                               // Next state: end of 9ms pulse (start of 4.5ms space)
    i = 0;
    return;
   case 1 :                                      // End of 9ms pulse
    //Serial.println("SLB simply the best1");
    if((timer_value > 19000) || (timer_value < 17000)){         // Invalid interval ==> stop decoding and reset
      nec_state = 0;                             // Reset decoding process
      TCCR1B = 0;                                // Disable Timer1 module
    }
    else
      nec_state = 2;                             // Next state: end of 4.5ms space (start of 562µs pulse)
    return;
   case 2 :                                      // End of 4.5ms space
    if((timer_value > 10000) || (timer_value < 8000)){
      nec_state = 0;                             // Reset decoding process
      TCCR1B = 0;                                // Disable Timer1 module
    }
    else
      nec_state = 3;                             // Next state: end of 562µs pulse (start of 562µs or 1687µs space)
    return;
   case 3 :                                      // End of 562µs pulse
    //Serial.println("SLB simply the best");
    if((timer_value > 1400) || (timer_value < 800)){           // Invalid interval ==> stop decoding and reset
      TCCR1B = 0;                                // Disable Timer1 module
      nec_state = 0;                             // Reset decoding process
    }
    else
      nec_state = 4;                             // Next state: end of 562µs or 1687µs space
    return;
   case 4 :                                      // End of 562µs or 1687µs space
    if((timer_value > 3600) || (timer_value < 800)){           // Time interval invalid ==> stop decoding
      TCCR1B = 0;                                // Disable Timer1 module
      nec_state = 0;                             // Reset decoding process
      return;
    }
    if( timer_value > 2000)                      // If space width > 1ms (short space)
      bitSet(nec_code, (31 - i));                // Write 1 to bit (31 - i)
    else                                         // If space width < 1ms (long space)
      bitClear(nec_code, (31 - i));              // Write 0 to bit (31 - i)
    i++;
    //Serial.print(i);
    if(i > 31){                                  // If all bits are received
      //Serial.print("NumBitsRec=");
      nec_ok = 1;                                // Decoding process OK
      detachInterrupt(0);                        // Disable external interrupt (INT0)
      return;
    }
    nec_state = 3;                               // Next state: end of 562µs pulse (start of 562µs or 1687µs space)
  }
}

ISR(TIMER1_OVF_vect) {                           // Timer1 interrupt service routine (ISR)
  nec_state = 0;                                 // Reset decoding process
  TCCR1B = 0;                                    // Disable Timer1 module
}
//--------------------------------------------------------------------------------------------

//FUNCAO FOTODIODO
void f_fotodiodo() {
  //range do osciloscopio -> entre cerca de 1v e 5.34v
  //VERIFICAR SE OS PINOS DOS DIODOS ESTAO CORRETOS
  //OU SEJA
  //photodiodePin corresponde ao valor do diodo da esquerda
  //photodiodePin2 corresponde ao valor do diodo da direita 
    f_set_velocidade(100);
    f_move_forward();
    int valorfd1 = analogRead(photodiodePin);
    int valorfd2 = analogRead(photodiodePin2); // potentiometer voltage

    float voltagefd1 = 5-(valorfd1/1024.0)*5;
    float voltagefd2 = 5-(valorfd2/1024.0)*5;
        Serial.println(String(voltagefd1,2)+"V - FD1");
        Serial.println(String(voltagefd2,2)+"V - FD2");
        Serial.println("   ");
        delay(1000); //delay 1000ms to prevent any duplicates
    if(voltagefd1>voltagefd2 && voltagefd1>4.50){
        f_set_velocidade(50);
       motor1.run(BACKWARD);
       motor2.run(FORWARD);
       delay(100);
       f_stop();
       delay(100);
       f_move_forward();
        
    }
    else if(voltagefd1<voltagefd2 && voltagefd2>4.50){
        f_set_velocidade(50);
        motor1.run(FORWARD);
        motor2.run(BACKWARD);
        delay(100);
        f_stop();
        f_move_forward();
    }
    else{
       f_move_forward();
    }
}

//--------------------------------------------------------------------------------------------
//FUNCAO ULTRASOM
void f_ultrasom() {
  delay(50);   //29ms should be the shortest delay between pings.
  unsigned int uS = sonar.ping(); //get ping time in microseconds (uS).
  Serial.print("Ping: ");
  int dist_cm=sonar.convert_cm(uS);
  Serial.print(dist_cm); // Convert ping time to distance and print result (0 = outside set distance range, no ping echo)
  Serial.println("cm");
  if(dist_cm<20 && dist_cm>0){
    f_move_right();
    delay(100);
  }
  else{
    f_move_forward();
  }
}
//--------------------------------------------------------------------------------------------
void f_set_velocidade(int v){

  motor1.setSpeed(v);
  motor2.setSpeed(v);
}

void f_stop(){

motor1.run(RELEASE);
motor2.run(RELEASE);
}

void f_move_forward(){
motor1.run(FORWARD);
motor2.run(FORWARD);
}
void f_move_backward(){

motor1.run(BACKWARD);
motor2.run(BACKWARD);
}
void f_move_right(){
f_set_velocidade(150);
motor1.run(FORWARD);
motor2.run(BACKWARD);
delay(100);
f_stop();
}
void f_move_left(){
f_set_velocidade(150);
motor1.run(BACKWARD);
motor2.run(FORWARD);
delay(100);
f_stop();
}


//trabalhando na main 
void setup()    {
  Serial.begin(9600);
  Serial.println("\nVoltage(V)Photodiode: Ready");
  Serial.print("--------------------------------------------------\n");
  Serial.println("Infrared Ready...");
  // Timer1 module configuration
  TCCR1A = 0;
  TCCR1B = 0;                                    // Disable Timer1 module
  TCNT1  = 0;                                    // Set Timer1 preload value to 0 (reset)
  TIMSK1 = 1;                                    // enable Timer1 overflow interrupt
  attachInterrupt(digitalPinToInterrupt(2), f_remote_read, CHANGE);       // Enable external interrupt (INT0)
}

void loop() {
  // Read the remote command 
  if(nec_ok){                                    
    // If the mcu receives NEC message with successful
    nec_ok = 0;                                  // Reset decoding process
    nec_state = 0;
    TCCR1B = 0;                                  // Disable Timer1 module
                                                 // Define: address = nec_code >> 16;
    command = nec_code >> 8;                     // Define: inv_command = nec_code;
    Serial.print("Command: ");
    //Serial.println(command);

    switch(command){
      case 8:
        Serial.println ("2");

        f_move_forward();
        break;
      case 240:
        Serial.println ("4");

        f_move_left();
        break;
      case 48:
        Serial.println ("5");
        f_stop();
        break;
      case 176:
        Serial.println ("6");

        f_move_right();
        break;
      case 208:
        Serial.println ("7");

        f_fotodiodo();
        break;
      case 16:
        Serial.println ("8");

        f_move_backward();
        break;
      case 144:
        Serial.println ("9");

        f_ultrasom();
        break;


      case 120:
        Serial.println ("INFO");
        velocidade=100;
        f_set_velocidade(velocidade);
        break;
      case 224:
        Serial.println ("TEXT");
        velocidade=150;
        f_set_velocidade(velocidade);
        break;
      case 58:
        Serial.println ("OK");
        velocidade=200;
        f_set_velocidade(velocidade);
        break;     
    }
    attachInterrupt(0, f_remote_read, CHANGE);     // Enable external interrupt (INT0)
  }
}