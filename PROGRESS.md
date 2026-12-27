# Stav
0.19.0 (17. 12. 2026): aplikácia ONO sa v telefóne aj v Android Auto volá „ONO v autě“ (balík sk.cockpit.ono a podpis nezmenené). Nové triedy v ono/src/main/java: OnoFilter (palivá z cenníka, CNG a umyváreň z OpenStreetMap v ono/src/main/assets/services.csv), OnoAverage (týždenný priemer ČSÚ CENPHMT, rozhranie Nearby bez zdroja), OnoSavings (úspora na nádrž, Natankované), OnoStats (lokálna štatistika navigácií so súhlasom a exportom). OnoBoard pridáva odhad zachádzky a porovnanie, OnoActivity má vzhľad TANK ONO s dennou a nočnou paletou. FuelPrices.saved má variant bez vekového limitu pre offline. Testy: 143 (12 nových v ono/src/test OnoFeaturesTest), lint 0 chýb. Podpísané APK je v %USERPROFILE%\.cockpit-tools\release-0.19.0 a je nainštalované na S24 Ultra. Záloha zdrojov 0.18.0 je v %USERPROFILE%\.cockpit-tools\backup-0.18.0-source. Snímky telefónu z Robolectric sú v docs/demo. Overenie v DHU a v Octavii zostáva otvorené.
0.18.0 (17. 12. 2026) sa sústreďuje na Cockpit ONO, hudobný prehrávač majiteľ ďalej nerozvíja. ONO v module ono má vlastnú logiku poradia (OnoBoard), polohy (OnoLocator), údajov auta (OnoCar), obrazovky PlaceListMapTemplate (OnoScreen, OnoPages) a nastavenia v telefóne (OnoActivity). Zdieľané zostali Station, FuelPrices, Language a ceny. Podpísané APK oboch aplikácií sú v lokálnom priečinku vydania mimo OneDrive a sú nainštalované na Galaxy S24 Ultra. Overenie v DHU čaká na spustenie servera hlavnej jednotky na telefóne, potom v Octavii. Pred zmenami 0.18.0 vznikla záloha zdrojov 0.17.1 mimo repozitára.

0.17.0 (17. 12. 2026) rozdeľuje Cockpit na dve aplikácie: hudbu sk.cockpit a Cockpit ONO sk.cockpit.ono (modul ono zdieľa zdroje). Vývoj prebieha lokálne na Windows majiteľa bez Gitu, zmeny zatiaľ nie sú na GitHube. Nový podpisový kľúč je mimo OneDrive a Gitu, starý kľúč z cloudu ChatGPT sa nepoužíva. Vetva work s opravou AutoPort ešte nie je zlúčená.

Na GitHube sú zdroje a výsledky vo vetvách main a work. Vetva builds obsahuje podpísané APK, zdrojové archívy a SHA-256 verzií 0.1.0 až 0.16.0. Kľúč a heslo sú mimo repozitára a vyžadujú samostatnú zálohu pred zánikom prostredia. Automatické podpisovanie CI zostáva vypnuté. Vydanie čaká na hardvérové overenie.

V tejto inštancii sú dočasné nástroje v /tmp. Na opakovanie:
```sh
export JAVA_HOME=/tmp/j/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/tmp/sdk ANDROID_USER_HOME=/tmp/androiduser GRADLE_USER_HOME=/tmp/gh
export PATH="$JAVA_HOME/bin:/tmp/g/gradle-8.11.1/bin:$PATH"
gradle -I /tmp/aa.init.gradle -I /tmp/robo.init.gradle --offline testDebugUnitTest lintDebug assembleRelease
```
V novej inštancii postupovať podľa README alebo workflow. Dočasné cesty nepredpokladať.

0.3.0 obsahuje ručné poradie, lokálne zálohy a zlúčenie playlistov. Výsledky 25 testov a neúspešný pokus na softvérovom AVD sú v TEST_RESULTS.md. Pre ďalšie testovanie inštalácie použiť KVM alebo fyzický telefón, neopakovať rovnaký pokus na TCG. Podpis a SHA-256 overené.

Verzia 0.4.0 pridáva TANK ONO. Spravovaný telefón nie je dostupný z izolovanej siete cloudu. IT_REVIEW.md obsahuje žiadosť o schválený test bez deaktivácie firemných pravidiel.

0.5.0 má priamy prehľad cien s označenou zálohou. V cloude nie je pripojené zariadenie. Pre schválený test použiť podklady IT_REVIEW.md. Aktualizované APK a zdroje zostávajú v /workspace.

Na GitHub Actions s KVM prešla čistá inštalácia vývojovej zostavy aj aktualizácia podpísaných APK 0.4.0 → 0.5.0. Rozsah kontrol a odkazy sú v TEST_RESULTS.md.

0.6.0 používa vlastný zoznam 47 staníc z verejných mapových odkazov prevádzkovateľa a presné zhody s korunovým cenníkom. Testy a hash sú v TEST_RESULTS.md. Pri obnove spustiť Review station links, skontrolovať výstup a porovnať s assets/stations.csv. Vzdialenosti zodpovedajú približným polohám. Živý test je oddelený od bežných testov.

Podpísané APK 0.6.0 je vo vetve builds. Inštalácia cez 0.5.0 na API 35 prešla. Výsledok je v TEST_RESULTS.md. Fyzický S24 Ultra a Octavia ostávajú neoverené.

0.7.0 je dostupná vo vetve builds. Inštalácia na emulovaných tabletoch API 26, 33 a 35 prešla. Hlásenie z fyzického tabletu s Androidom 13 nemá podrobný kód chyby. Zariadenie nie je pripojené k ADB v cloude. Nepublikovať snímky identifikátorov.

Windows a USB pre T20S. Vetva builds obsahuje Cockpit-T20S-USB.zip s overenou 0.7.0 a českým návodom. Skript scripts/windows/Cockpit-USB.cmd kontroluje otisky aj model a vyžaduje potvrdenie pred inštaláciou. Pri zmene Platform Tools aktualizovať až po overení nového archívu od Googlu. Kód z fyzického zariadenia zatiaľ chýba.

0.8.1 pridáva panel CockpitPanel s režimom Jazda na telefóne a tablete. Podpísané APK, zdroje a Cockpit-T20S-USB-0.8.1.zip sú vo vetve builds. Päť snímok rozloženia v docs vzniklo z testov Robolectric. Presné výsledky sú v TEST_RESULTS.md. Fyzický T20S, S24 Ultra, DHU a Octavia stále čakajú na overenie.

Dodatočné testy 0.8.1 potvrdili srdce aj pri nepretržitom prehrávaní na API 35, obe vetvy výberu zo zoznamu a rozbalenie vydaného USB balíka na Windows. 53 lokálnych testov prešlo. Kód aplikácie sa od vydania nezmenil. Neopakovať starú diagnostiku srdca pomocou zdieľaného XML. Použiť scripts/audio-focus/PanelTest.java cez emulator.yml.

0.8.2 opravuje prístup cez Android MediaBrowser. Pôvodný test pred opravou vypršal. Po oprave prešiel v emulátore Android 15 na vývojovej zostave. Vo vetve builds je APK, ZIP zdrojov z 9d2e0b1, balík inštalácie T20S a samostatný Cockpit-DHU-Windows.zip. Nástroj DHU bez telefónu otestoval iba štart. Fyzické overenie je otvorené.

0.8.3 zruší plánovanú obnovu po otvorení ChatGPT z Cockpitu a vypína časovače prehrávania v pauze. Prešlo 61 lokálnych testov, inštalácie, Windows aj skúška podpísanej aktualizácie a prehrávania. Archívy 0.8.3 sú na builds. Pri ďalšom overení uprednostniť fyzický test podľa NEXT_STEPS.md. Nevyvodzovať úsporu batérie bez merania na telefóne.

Český web je na https://adamcool25.github.io/SkodaOctaviaOps/ a návod pre Android Auto v sekcii #auto. GitHub Pages číta koreň gh-pages. Zdroje sú v scripts/site a site/status.json. Pri otvorení web načíta posledný stav z main, pri výpadku zobrazí vloženú kópiu. Stav úloh je ručne udržiavaný. Zmeny v kóde webu nasadiť cez scripts/site/publish.sh po pushnutí main.

Web #work zobrazuje tri plánované verzie a kritériá pre 1.0. Sekcia #tablet vysvetľuje použitie T20S. Prešli build.py --check a lokálny Chromium test pri šírkach 320, 390, 768 a 1280 px vrátane filtra histórie, rozbalenia plánu a navigácie. Fyzické zariadenia zostávajú neoverené.
Gradle offline testDebugUnitTest lintDebug assembleRelease prešlo (4 úlohy vykonané, 73 aktuálnych).

Cockpit-S24-USB-0.8.3.zip je na builds. Windows CI 49800490798 overilo archív, nástroje Google, simulované modely a chybu nedostatku miesta bez úniku detailov. Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné (4 vykonané, 73 aktuálnych). Web build.py --check a Chromium na štyroch šírkach prešli. ADB v cloude nenašlo zariadenia. Inštalácia ani spustenie na fyzickom telefóne neboli overené.

0.8.4 pridáva kontrolu aktualizácií, overenie podpisu, verzie a SHA-256 a systémové potvrdenie. Používateľ potvrdil funkčný Cockpit 0.8.3 na S24 Ultra cez bezdrôtové ADB. USB hlásilo USB_CHYBA. Prešlo 68 lokálnych testov, lint a zostavenie, kontroly Windows a stiahnutie APK a latest.json z GitHubu. Testy telefónu s 0.8.4 a auta zostávajú otvorené.
Na API 35 prešla aktualizácia 0.8.3 → 0.8.4 cez ADB aj prehrávanie. Používateľ hlási pri 0.8.4 neúspešný systémový inštalátor, navrhnutá aktualizácia cez Wi-Fi. Web obsahuje návod v #wifi.

Web #review obsahuje 25 návrhov, miestny koncept a odovzdanie cez GitHub alebo chat. /goal používa node scripts/site/decisions.cjs. Prešli testy čítačky, načítanie živých Issues bez hlasov a simulované rozhodnutia v prehliadači. Nebolo vytvorené žiadne skúšobné verejné issue.

## 0.9.0
Používateľ schválil v chate 17 funkcií. V 0.9.0 sú stations, fuel, prices a maps. Spoločná cena sa zobrazuje raz pre zvolený produkt, rozdiely sa označujú a chýbajúce ceny sa nedopĺňajú. Predvolená je Nafta, dá sa zmeniť. Prešlo 73 testov, zostavenie, podpis, porovnanie stiahnutého APK a overenie webu.
Zostáva 13 schválených položiek: route, alerts, parking, trip, brief, offline, alias, chat, recent, queue, volume, night, profiles. Pred implementáciou načítať prípadné zmeny rozhodnutí. Ďalších 8 funkcií nemá schválenie. Hardvérové skúšky na S24 Ultra a v Octavii zostávajú otvorené.

## 0.10.0
Implementované parking, trip, route a alerts. Miesto sa ukladá ručne do lokálnych predvolieb, s kontrolou veku a zobrazením presnosti. Pripravená cesta uchováva cieľ, výber hudby a stanice a voliteľné mestá s minútami. Predpoveď pri príjazde a oba zdroje MeteoAlarm prešli živou skúškou. 81 miestnych testov, lint a zostavenie úspešné. Fyzické overenie stále chýba.
Z 17 schválených zostáva 9: brief, offline, alias, chat, recent, queue, volume, night, profiles. Pred ďalšou prácou znovu načítať rozhodnutia vlastníka.

## 0.11.0
Doplnené brief, offline, alias a chat. Spolu 12 zo 17 schválených, zostáva recent, queue, volume, night, profiles. Spoločná cena TANK ONO platí aj pre prehľad pred cestou. Pri konkrétnej stanici sa číta len cena z jej riadku. V miestnom režime vyžaduje rozpoznávanie Android 12+, príslušný model a povolenie mikrofónu. Overenie na S24 Ultra a v skutočnej Octavii zostáva otvorené. Pred ďalšou implementáciou skontrolovať GitHub Issues a chat.

## 0.12.0
Implementované recent, queue a volume. Spolu 15 zo 17 schválených, zostáva night a profiles. História obsahuje maximálne 12 albumov a playlistov. Ručne zmenené poradie sa uloží oddelene od pôvodného playlistu. ReplayGain je voliteľný a iba znižuje hlasitosť. Stále chýba overenie na S24 Ultra a v skutočnej Octavii IV. Pred ďalšou implementáciou skontrolovať GitHub Issues a chat.

Aktualizácia podľa fotografií z Octavie IV potvrdzuje zobrazenie katalógu Android Auto. Nové rozhodnutia vlastníka v Issues 1 a 2 dopĺňajú wifi, usb, backup, check, litres, book a layout. Celkom 24 schválených, samostatný návrh tablet zamietnutý.

## 0.13.0
Pridané night a profiles. Implementovaných 17 z aktuálnych 24 schválených. Ďalšie podľa Issues 1 a 2 sú wifi, usb, backup, check, litres, book, layout. Tablet ako vlastný panel zamietnutý. Pri litres ide o predpokladanú sumu v Kč za zadané litre pri cene za liter. Kontrolovať spoločnú cenu TANK ONO a individuálne výnimky. Znovu skontrolovať GitHub Issues a chat pred implementáciou.
Spúšťač Google DHU vo Windows podporuje W cez spárované ADB a U cez USB. Priamo v cloude chýba pripojený telefón, výsledné zobrazenie DHU zatiaľ neoverené. Octavia zobrazila katalóg v režime MBS. Neprenáša sa úvodná aktivita Dashboard.

## 0.14.0
Doplnené wifi, usb, backup a check. Spolu 21 z 24 schválených, zostáva litres, book a layout. Pred implementáciou a vydaním znovu skontrolovať GitHub Issues a chat. Spoločný sprievodca Windows v scripts/windows/connect je viazaný na konkrétnu verziu a SHA-256 APK. Pri zmene verzie upraviť aj archív, odkaz v site/status.json a test vo windows.yml. Stále chýba fyzický test na Galaxy a v aute okrem doloženého zobrazenia katalógu.

## 0.15.0
Doplnené litres, book, layout. 24 z 24 schválených funkcií implementovaných. Samostatný panel pre tablet zostáva zamietnutý. Pred ďalšou prácou načítať rozhodnutia GitHub Issues a chat. Majiteľ potvrdil zobrazenie katalógu a počuteľnú hudbu v Octavii IV na skoršej inštalácii. Presné číslo tejto verzie neuviedol. Volant a návrat po odpojení ešte neskúšal. Živý DHU a posledná verzia na Galaxy a v aute zatiaľ neoverené. Kontrolný postup je na webe v časti #drive-test. Nevydávať verziu 1.0 na základe výsledku emulátora.

Po vydaní prešli aj tri simulácie oneskoreného pripojenia Bluetooth v DashboardTest. Spolu 114 testov. Bez zmeny APK. Skúška na Galaxy a v Octavii zostáva otvorená.

## 0.16.0
Majiteľ potvrdil inštaláciu a ukázal živé DHU na Windows s hudbou a mapou. Presná verzia na snímkach nie je doložená. V chate schválil TANK ONO pre Android Auto. Aplikácia teraz deklaruje media aj template. Nová služba Cockpit ONO čaká na skúšku v spúšťači DHU a v skutočnej Octavii cez SmartLink. AndroidX app-projected 1.4.0 je v tomto prostredí uložený v /tmp/aamaven z Google Maven, inde stačí štandardné google().
