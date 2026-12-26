# CAR.md

Dati tecnici confermati sull'hardware su cui gira questo launcher. Tutto quello qui sotto è
verificato o dato per assodato, non ipotesi.

## Veicolo

- **VW Polo 6R**, piattaforma **PQ25**.

## Head unit

- **Modello**: XY Auto **F9212B** (stessa board rimarchiata anche come Roinvou, Gearelec, ecc.).
- **Build id**: `f9212b_00020_v001`.
- **SoC**: Allwinner **T3**, board **K2001M** — quad Cortex-A7 @1.3GHz.
- **RAM**: 2 GB.
- **ABI**: 32-bit **armeabi-v7a** (Cortex-A7) + arm64. Se si includono librerie native, mettere
  entrambe le ABI.
- **MCU firmware**: XY AUTO **J7.3** — gestisce ACC/accensione, radio, volume, comandi al volante.
- **Decoder CANbus**: Raise **CAN Pro 9.0.2**, profilo **VW PQ "Dasauto All"** (corretto per la Polo 6R).
- **OS**: Android **10** dichiarato (AOSP stock, versione spesso gonfiata dal vendor). **Non** è
  Android Automotive e **non** è Android Auto: è Android normale con un launcher del vendor sopra.
- **Schermo**: landscape fisso, ~**1024×600**, densità bassa (mdpi/hdpi).
- **Porte**: due USB-A host.
- **Stack audio del launcher vendor**: Media / GIS / BackCar / Ring / Call / AuxIn.
- **Rete**: MAC stabile `00:08:22:8a:2e:fc`. L'IP osservato è `192.168.1.115` ma via DHCP può
  cambiare — per ritrovare l'unità cercare il MAC, non l'IP.

## Sviluppo app (Android stock)

Sviluppo Android classico: niente `android.car`, niente `CarPropertyManager`, niente flavor
Automotive, niente SDK speciali. Paletti pratici di questo hardware:

- **minSdk basso** (24, volendo 21): la "Android 10" dichiarata è inaffidabile, così l'app si
  installa comunque anche se sotto girasse un Android più vecchio. `targetSdk` alto a piacere.
- **Niente Google Play Services garantiti**: queste unità cinesi spesso non hanno i GMS (o sono
  rotti). Evitare dipendenze hard da FusedLocationProvider (usare `LocationManager` di AOSP),
  Google Maps SDK (usare osmdroid / MapLibre), Firebase / push, Google Sign-In.
- **Orientamento**: progettare landscape fisso 1024×600 a densità bassa; testare con quelle misure,
  non in verticale.
- **Ciclo sonno/risveglio** (la vera particolarità): l'unità non si spegne mai del tutto — al
  togliere il quadro va in deep sleep, e al riaccendere non fa un boot vero. Conseguenze:
  - `BOOT_COMPLETED` non arriva quasi mai: per l'autostart all'accensione affidarsi all'evento
    **ACC ON del vendor** o allo **screen-on**, non al boot.
  - C'è un **task-killer aggressivo** che chiude le app in background al sonno. Per sopravvivere,
    aggiungere l'app alla whitelist nel menu di fabbrica ("App Settings").

## Installazione (il flusso assodato)

Per far girare un'app propria **non serve ADB**:

1. Build dell'APK (debug o release, uguale).
2. Copia su una chiavetta USB **FAT32** (`usb mode = host`, vedi sotto).
3. Sulla Polo: file manager → chiavetta → tocca l'APK → Installa.

Per aggiornare in place: stesso `applicationId`, `versionCode`/`versionName` più alti — si
sovrascrive senza disinstallare.

## Menu di fabbrica

- **Codice**: **8888** (confermato). Da provare in alternativa: 3368, 1617, 0000.
- Password "style/logo": 111333 oppure 222888.
- **USB mode**: Factory → *USB settings* → `usb mode` commuta la porta tra **host** e device.
  Tenerlo su **host** per l'uso normale (legge chiavette/dongle). La modalità *device* non serve
  (il tentativo ADB via cavo non ha mai funzionato su questa unità).
- **Non toccare** *Protocol settings* / *Protocol Parameter settings* / *Export the config*:
  configurano il CAN della Polo.

## ADB via Wi-Fi (opzionale, già predisposto)

Serve solo per comodità (logcat, deploy in un click, reverse del CAN), non per usare l'app. Le
porte USB non espongono ADB in rete; il metodo confermato funzionante **senza root** (SELinux
permissivo su queste T3) è via terminale installato sull'unità:

1. Installare un emulatore di terminale (es. Terminal Emulator for Android, `jackpal.androidterm`).
2. Nel terminale: `setprop persist.adb.tcp.port 5555` (variante: `service.adb.tcp.port 5555`).
   Verifica con `getprop persist.adb.tcp.port` → deve stampare `5555`.
3. Riavviare l'unità (al riavvio il demone ADB parte in ascolto sulla rete).
4. Dal Mac: `adb connect <ip>:5555`, poi accettare il popup sullo schermo della Polo.

## Dati dell'auto (CAN) — canale Android verificato, non ancora integrato nel codice

La catena è: **CAN Polo (PQ25) → scatola Raise → UART seriale 38400 8N1 → MCU (J7.3) → servizio
vendor Android → launcher**. L'app **non** parla con la seriale: quella la gestisce l'MCU. Per
leggere i dati bisogna agganciarsi al servizio Android del vendor che li ridistribuisce (broadcast?
AIDL? content provider? — da determinare decompilando launcher e app CAN/MCU, serve ADB per
`adb pull`).

### I due cervelli dell'unità

Dentro l'head unit ci sono due cervelli distinti. Il primo è un **MCU** (firmware XY J7.3): un
microcontrollore che gestisce le cose "da autoradio" — accensione/ACC, volume, radio — e che dialoga
con la seriale della scatola Raise. Il secondo è il **SoC Allwinner T3**, che fa girare Android.

L'MCU legge la seriale della Raise e passa i dati ad Android attraverso un'altra seriale, interna
all'unità. **Android non tocca mai la seriale della Raise: quella porta è dell'MCU.** È un punto da
tenere a mente: dalla propria app non si può aprire `/dev/ttyS*` per leggere il CAN, perché quella
porta è già occupata dall'MCU e comunque sta a monte della nostra catena.

Sul lato Android, il vendor ha un **servizio di sistema** (un'app o un servizio preinstallato) che
riceve i dati dall'MCU e li ridistribuisce alle altre app. Questo è il livello delle "API" a cui
possiamo agganciarci, ed è l'unico raggiungibile dal nostro launcher: quando il launcher del vendor
mostra la velocità o la retromarcia, non parla col CAN, chiede a questo servizio. Il modo con cui il
servizio distribuisce i dati — broadcast Intent, interfaccia AIDL o content provider — era l'incognita
del reverse engineering: ora è **determinato** (vedi sotto, "Il canale Android verificato").

Segnali che il profilo VW PQ espone (non di più): porte, freno a mano, retromarcia, comandi al
volante, velocità, giri motore, voltaggio, temperatura esterna, carburante, km.

Riferimenti per il reverse del protocollo seriale Raise VW(PQ) (frame: header `0x2E`, function id,
length, data, checksum): `github.com/icarome/VwRaiseCanbox`, `github.com/smartgauges/canbox`.
Documentazione della piattaforma T3 K2001: `github.com/ejasmudar/K2001AndroidHUInfo` e il thread
4pda #840515.

### Il canale Android verificato (reverse di `com.xygala.canbus`, dic 2026)

Decompilando l'app `com.xygala.canbus` (il suo APK estratto dall'unità, analizzato con JADX via REA)
la catena lato Android è ora **confermata leggendo il codice**, non più ipotizzata. I pezzi chiave
stanno nella classe `com.xygala.canbus.CanbusService`.

**Chi possiede la seriale: un servizio di framework, non un'app.** Esiste un servizio registrato
nell'Android `ServiceManager` col nome **`canbus_service`**. È lui, dentro la ROM, a leggere la
seriale dell'MCU; è il vero produttore dei dati. `CanbusService` ci si aggancia così:

```java
ICanbusService.Stub.asInterface(ServiceManager.getService("canbus_service"))
```

e registra una callback `ICanbusInterface` il cui metodo `onResult(byte[] data, int arg1)` consegna i
**frame grezzi**. Il primo byte è il marcatore di frame: `0x2E` (`.`, l'header Raise già noto), `0x55`,
`'B'`, `'S'`, `'R'`, `'E'`. Quindi né il launcher né l'app canbus toccano la seriale: sono **client**
di `canbus_service`.

**Come i dati escono verso le altre app: broadcast del PDU grezzo.** A ogni frame ricevuto,
`CanbusService` ri-trasmette il PDU a tutto il sistema (metodo `sendPduses`):

```java
Intent i = new Intent("xy.auto.canbus.RX_DATA_CON");
i.putExtra("KEY_RXDATA", da);   // da = byte[] del frame Raise grezzo
mContext.sendBroadcast(i);
```

**Aggancio consigliato per il nostro launcher** (nessun privilegio, nessun root): un
`BroadcastReceiver` registrato sull'action **`xy.auto.canbus.RX_DATA_CON`**, che legge l'extra
**`KEY_RXDATA`** (`getByteArrayExtra`) = il frame Raise grezzo (header `0x2E`), e lo decodifica. La
decodifica dei singoli segnali (velocità, giri, retromarcia, porte…) vive nelle classi
`com.xygala.canbus.dasauto.*` (profilo VW "Dasauto"; la Polo è piattaforma **PQ**, classe
`Raise_Dasauto_PQ_Carset`) e combacia col riferimento `smartgauges/canbox` profilo Raise VW(PQ).
L'id del profilo auto è `CanbusUser.Raise_DasAuto = 1001001`.

**Aggancio alternativo (più difficile): AIDL diretto.** Fare da sé quello che fa `CanbusService`:
`ServiceManager.getService("canbus_service")` + `ICanbusService`/`ICanbusInterface`. Servono però gli
stub `.aidl` (da estrarre dall'APK) e molto probabilmente privilegi di sistema. Il broadcast è la via
semplice; questa resta per quando servisse anche **mandare** comandi al CAN.

**Altri nomi utili visti nel codice** (da verificare sul nostro firmware prima di affidarcisi):
- config/cambio profilo: broadcast `canbus.intent.action.change`, extra `canset_choose_value`;
- ingresso messaggi alternativo: action `canbus.intent.action.msg`;
- comando verso il CAN: `ToolClass.sendDataToCan(ctx, byte[])`, con frame in uscita tipo
  `{4, -128, 2, pos, sel, 0,0,0,0,0}` (vedi `CanbusService.updateData`).

**Avvertenza.** Questi nomi vengono dall'APK *della nostra* unità, quindi sono il riferimento giusto,
ma nulla è stato ancora provato a runtime sulla macchina: prima di costruirci sopra, confermare che
il broadcast `xy.auto.canbus.RX_DATA_CON` arrivi davvero (es. un receiver di prova che logga i byte).

**Repo open source verificate** (reverse dello stesso stack / protocollo Raise):
- `github.com/smartgauges/canbox` — firmware scatola CANbus, profili Raise VW(PQ)/MQB, seriale 38400;
- `github.com/icarome/VwRaiseCanbox` — libreria che emula la scatola Raise VW, 38400;
- `github.com/Mcad76/MCad_CarLauncherPro` — launcher Android 1024×600 con note sui broadcast XY-AUTO
  (`xy.auto.canbus.*`, `com.xygala.canbus.printdata`);
- `github.com/mrt9634/MRT-Pars` — dashboard Kotlin per unità XY Auto con auto-discovery delle sorgenti CAN.
