# Škoda AI Cockpit · 0.16.0

[**Prehľad vývoja a história verzií v češtine**](https://adamcool25.github.io/SkodaOctaviaOps/) · [Spustenie v aute](https://adamcool25.github.io/SkodaOctaviaOps/#auto)

[Stiahnuť APK 0.16.0](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.16.0.apk) · [Všetky testovacie zostavy a kontrolné súčty](https://github.com/Adamcool25/SkodaOctaviaOps/tree/builds)

Osobná skúšobná verzia pre Android 8 a novší, cieľové API 35. Verzia 0.16.0 ešte čaká na test na Galaxy S24 Ultra a v Octavii IV. Bez rootu, úprav auta a OpenAI API. Neoficiálny projekt.

## ONO v autě (Android Auto) · 0.20.0
Aplikácia pre pumpy TANK ONO (balík sk.cockpit.ono, zobrazovaný názov „ONO v autě“) je samostatná vedľa hudby. Verzie 0.17.x až 0.19.0 sú zatiaľ iba lokálne.
1. Pred cestou otvorte v telefóne **ONO v autě** (žltá ikona s červeným ONO). Hore je dnešná cena vášho paliva, rozdiel proti týždennému priemeru ČR (ČSÚ) a úspora na plnú nádrž. Povoľte presnú polohu a, ak to Android ponúkne, údaje o palive a dojazde z auta. Zvoľte palivo, objem nádrže, čo musí pumpa mať (nafta, Natural 95, 98, LPG, AdBlue, CNG, umyváreň), obľúbené stanice, jazyk a prípadne automatickú navigáciu. Vzhľad sa riadi denným a nočným režimom telefónu.
2. V Android Auto otvorte **ONO v autě**. Mapa ukazuje vašu polohu a stanice (logo ONO; obľúbené majú v zozname ★), najlepšia stanica je hore. Ozubené koliesko otvorí nastavenia. V nadpise je spoločná cena, rozdiel proti priemeru ČR a pri staršom cenníku „uložená cena z …“. Pri jazde majú prednosť stanice pred vami a pri stanici je „po cestě“ alebo odhad zajížďky v minútach. Ak auto posiela dojazd, stanice mimo dojazdu sú na konci.
3. **Klepnutie na stanicu otvorí detail s veľkým tlačidlom Navigovať**, ktoré odovzdá cieľ navigačnej aplikácii vybranej Android Auto (napr. Mapy.com, ak ju v aute používate). Počas jazdy sa poradie nemení, kým sa nezmení najlepšia stanica, a najviac dvakrát za zobrazenie.
4. Tlačidlá na mape: palivo, ★ Obľúbené a Všetky (A–Z, detail s cenami, porovnaním a úsporou, Navigovať, ★ a Natankované). Natankované pripočíta úsporu jednej plnej nádrže k mesiacu a roku, súčty sú v telefóne. Novšie Android Auto obnoví polohu a ceny potiahnutím zoznamu, staršie tlačidlom Obnoviť.
5. Bez signálu aplikácia použije posledný uložený cenník a priemer, zoznam staníc je v APK. Bez polohy sa zobrazí riadok Povoliť polohu, obľúbené stanice a zoznam A–Z.
6. Štatistika navigácií je voliteľná, iba v telefóne, so súhlasom a exportom do súboru CSV. Nič sa neodosiela.
7. [Spustite DHU](https://adamcool25.github.io/SkodaOctaviaOps/#dhu) po zapnutí servera hlavnej jednotky v telefóne. Android Auto rozhoduje o zobrazení, názve aj počte položiek a aplikáciu z APK mimo Google Play môže skryť. Zdroje: stanice © OpenStreetMap (ODbL), priemer ČSÚ CENPHMT (CC BY 4.0), ceny tank-ono.cz. Obmedzenia sú v KNOWN_ISSUES.md.
## Prehľad a Jazda
Pri parkovaní klepnite na srdce pre pridanie alebo odobratie obľúbenej skladby. Riadok pod prehrávačom otvorí aktuálny zoznam skladieb. Klepnutím na počasie rozbalíte štyri hodiny vrátane pravdepodobnosti zrážok. Na šírku sa na väčších displejoch zobrazia dva stĺpce.

Pred cestou zapnite režim **Jazda** ikonou auta. Ostane čas, pripojenie, aktuálna skladba, tri veľké tlačidlá a stručné počasie. Pri zistenej projekcii Android Auto sa režim na hlavnom paneli telefónu vynúti a po odpojení sa obnoví ručná voľba. Aplikácia nezisťuje pohyb vozidla. Displej auta ovláda Android Auto. Pri jazde používajte ovládanie na volante.

[Režim Jazda](docs/drive.png) · [Denný vzhľad](docs/day.png) · [Tablet](docs/tablet.png)
Snímky z Robolectric používajú ukážkovú skladbu, čas a predpoveď.

## Inštalácia
1. Na spravovanom telefóne požiadajte správcu o schválenie testovacieho balíka Cockpit-0.16.0.apk a inštaláciu firemným kanálom. [Podklady pre správcu](IT_REVIEW.md). Na súkromnom zariadení, kde je inštalácia povolená, otvorte podpísané APK v správcovi súborov.
2. Otvorte aplikáciu a povoľte prístup k hudbe. Do Music skopírujte aspoň dve lokálne nahrávky. Stiahnuté skladby chránené Spotify nie sú samostatné hudobné súbory. V knižnici vyberte album, interpreta, priečinok alebo skladbu. MP3, AAC a FLAC závisia aj od kodeku. Obal sa zobrazí pri dostupnej miniatúre od Androidu 10.
3. Počas prehrávania pridajte skladbu do Obľúbených alebo Môjho mixu. Nastavenia → Ďalšie umožňujú zvoliť playlist pri prvom stlačení ▶ v prázdnom prehrávači, vzhľad, adresu domova a zdieľať diagnostický súhrn.
4. Pripojte telefón k Android Auto. Medzi médiami hľadajte Škoda AI Cockpit. Ak chýba, skontrolujte prispôsobenie spúšťača. Android Auto môže APK mimo Play skryť. Pre vývojársky test médií podľa dostupnosti otvorte nastavenia Android Auto, opakovane klepnite na verziu, potvrďte vývojársky režim a v jeho ponuke skontrolujte Neznáme zdroje. Povoľujte iba na kontrolovaný test dôveryhodného APK. Táto voľba je oddelená od inštalácie v telefóne. Bezpečnostné obmedzenia jazdy ponechajte aktívne.
5. Pre obnovenie zvoľte v aute Cockpit ako posledný prehrávač. V aplikácii zapnite pokračovanie a ponechajte pauzu po odpojení. Otestujte odpojenie počas hudby aj po ručnej pauze. Ak Android službu ukončil, skúste systémové Play. Pri nečakanom prehrávaní skontrolujte aj samostatnú automatiku Android Auto.
6. Funkcie telefónu používajte pri parkovaní. Hovoriť s ChatGPT otvorí nainštalovanú aplikáciu a pozastaví vlastnú hudbu. Prihláste sa priamo v ChatGPT, klepnite na hlas, ukončite rozhovor a po návrate stlačte **Pokračovať v hudbe** alebo ▶. Cockpit nezískava údaje účtu. Vlastné hlasové príkazy spúšťa samostatné tlačidlo. Skúste „Ďalšia skladba“, „Pusti Whitney Houston“, „Aké je počasie?“ alebo „Spusti navigáciu domov“. Predvolené rozpoznávanie preferuje offline režim, poskytovateľ môže použiť internet.
7. Pre predpoveď zadajte mesto, prázdna hodnota zruší aktualizácie. Aktualizuje sa po otvorení a každých 30 minút pri zobrazení. Moja poloha jednorazovo použije približnú sieťovú polohu na Android 11+. Mesto alebo súradnice dostáva [Open-Meteo](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). Domáca adresa sa pri navigácii odovzdá mapovej aplikácii.

### Ak sa zobrazuje „Aplikace se nenainstalovala“
Na vlastnom zariadení otvorte [podpísané APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.16.0.apk) zo súborov v priečinku Stažené. Skontrolujte veľkosť 4164370 bajtov. Archív zdrojov ani nepodpísaný výstup CI nie sú inštalátory. Overte voľné miesto v internom úložisku a skontrolujte, či nie je nainštalovaná iná zostava Cockpitu. Nemažte údaje. Pri pravidlách správcu kontaktujte správcu.

Pre **T20S s Windows 10 alebo 11** je pripravený [balíček s českým návodom](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-T20S-USB-0.16.0.zip). Rozbaľte ho celý, prečítajte `CTI-ME.txt` a použite `Cockpit-USB.cmd` na dôveryhodnom PC. Skript overí priložené APK a nástroje Google podľa SHA-256. Pri zmene oficiálnej verzie nástrojov sa zastaví. Kontroluje model a po súhlase spustí `adb -d install -r` cez USB. Pri neúspechu pošlite len kód chyby, nie celý výpis. Po teste vypnite ladenie USB. Na spravovanom zariadení postupujte podľa správcu.

Ak máte vlastný tablet už autorizovaný cez USB na dôveryhodnom PC s [Android SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools), v priečinku s adb a APK možno skúsiť aktualizáciu príkazom `./adb install -r Cockpit-0.16.0.apk`. Nechajte pripojené len testovacie zariadenie. Pre diagnostiku stačí kód `INSTALL_FAILED_…` alebo `INSTALL_PARSE_FAILED_…`, bez logov alebo identifikátorov. Pri `UPDATE_INCOMPATIBLE` skontrolujte pôvod a podpis staršej inštalácie. Pri `INSUFFICIENT_STORAGE` uvoľnite internú pamäť. Pri `USER_RESTRICTED` skontrolujte pravidlá zariadenia. Nevypínajte ochranu zariadenia.

### Návrat po odpojení
Ak zapnete pokračovanie aj pauzu po odpojení, Cockpit pri návrate projekcie obnoví predtým spustenú hudbu. Ručná pauza sa zachová. Ak po odpojení otvoríte ChatGPT z Cockpitu, automatické pokračovanie sa zruší aj počas čakania na zvukový výstup. Po rozhovore použite tlačidlo Pokračovať v hudbe alebo ▶. Cockpit nevie sledovať koniec rozhovoru. Samostatný príkaz Play z Android Auto alebo iného ovládača môže hudbu spustiť.

### Prehrávač od 0.7.0
Prvé ▶ spustí prvú dostupnú skladbu, prípadne zvolený playlist. Pri prehrávaní posuvník ukazuje uplynutý aj celkový čas a umožňuje presun v skladbe. Režimy náhodného prehrávania a opakovania sa ukladajú. Pri návrate projekcie aplikácia počká najviac 12 sekúnd na zvolený výstup. Spustenie vyžaduje aktívnu mediálnu službu a povolené pokračovanie.

[Široké rozloženie na tablete v Robolectric](docs/tablet.png)

## Aktualizácie v telefóne

Od 0.8.4 použite Nastavenia → Aktualizácie. Z 0.8.3 alebo pri neúspechu systémovej inštalácie môžete na už spárovanom PC aktualizovať pomocou `adb install -r Cockpit-0.16.0.apk`. Neodinštalujte pôvodnú aplikáciu. Po teste vypnite ladenie. Používateľ potvrdil inštaláciu a spustenie 0.8.3 na Galaxy S24 Ultra cez bezdrôtové ADB.

Pri otvorení panelu mimo režimu Jazda sa raz za 24 hodín od poslednej úspešnej kontroly načíta malý súbor latest.json z raw.githubusercontent.com. V Nastaveniach sa pri novej verzii objaví jej číslo. Tlačidlo Aktualizácie vykoná kontrolu ihneď. Po zaparkovaní potvrďte stiahnutie. Pri prvom použití môže Android vyžiadať povolenie inštalácie z Cockpitu. Potom znovu otvorte Aktualizácie a potvrďte inštaláciu v systéme. Ak to pravidlá zariadenia nedovoľujú, kontaktujte správcu. Počas projekcie a v režime Jazda je ponuka skrytá. Parkovanie potvrdzuje vodič, aplikácia nezisťuje rýchlosť auta.

Pre vydavateľa je potrebné zvýšiť versionCode aj versionName, aktualizovať CHANGELOG.md a site/status.json, overiť podpis APK, potom spustiť `python3 scripts/update-feed.py cesta/Cockpit-X.Y.Z.apk`. Do koreňa builds vložte spolu s podpísaným APK aj vygenerovaný latest.json a obnovte SHA256SUMS. Aplikácia vyžaduje zhodný podpis, balíček aj údaje o verzii, zhodný SHA-256 a vyšší versionCode.

Inštalujte podpísané APK s rovnakým balíkom sk.cockpit, tým istým kľúčom a vyšším versionCode priamo cez starú verziu. Neodinštalujte ju a nemažte dáta. Playlisty používajú identifikátory MediaStore, ktoré sa po presune súborov môžu zmeniť. Pri konflikte podpisu zastavte inštaláciu. Záloha kľúča je nevyhnutná, v Git nie je.

## Vývoj a distribúcia
JDK 21, Gradle 8.11.1, Android SDK Platform 35, Build Tools 35.0.0. Nastavte ANDROID_HOME a spustite `gradle testDebugUnitTest lintDebug assembleRelease`. Vzniknú dve aplikácie: hudba v build/outputs/apk/release a Cockpit ONO v ono/build/outputs/apk/release. Testy ONO pre vodiča sú v ono/src/test (Robolectric a androidx.car.app app-testing), ONO používa Car App Library 1.8.0. Android Auto zobrazuje z jedného balíka iba jednu položku, preto ONO nemôže byť v hudobnom balíku. Výstupy pred podpisom nie sú inštalovateľné. Workflow v .github/workflows/android.yml overí testy a vytvorí artefakty. Na main je podpisovanie voliteľné. Po nastavení tajomstiev zapnite premennú repozitára `COCKPIT_SIGNING_ENABLED` na `true`. Používa oddelené prostredie GitHub Actions signing. Nastavte ochranu prostredia pre main a tajomstvá COCKPIT_P12_BASE64 (Base64 súboru cockpit.p12 bez zalomení) a COCKPIT_PASSWORD (heslo). Neukladajte ich do Git ani chatu. Potom stiahnite artefakt Cockpit a rozbaľte APK.

[Skutočné vykreslenie na výšku](docs/phone.png) · [Na šírku](docs/landscape.png) · [Vizuálny koncept oboch obrazoviek](concept.png) · [Limity](KNOWN_ISSUES.md) · [Testy](TEST_RESULTS.md)

## Funkcie od 0.2.0
Na telefóne otvorte **Nastavenia → Ďalšie**. V češtine použite **Nastavení → Další**.

- Jazyk aplikácie ponúka slovenčinu, češtinu a systémový jazyk (pre ostatné jazyky slovenčina). Češtinu hlasových povelov zapnite nezávisle v prvom dialógu nastavení.
- V časti Priečinky a USB pridajte lokálny priečinok cez systémový výber. Potvrďte čítanie. Aplikácia prehľadá aj podpriečinky. Pri opätovnom zapojení média použite Obnoviť. Odobratie prístupu súbory nezmaže. Pre hudbu už viditeľnú v systémovej knižnici tento krok vynechajte, inak sa môže zobraziť dvakrát.
- V časti Správa playlistov vytvorte alebo odstráňte zoznam. Pri prehrávanej skladbe zvoľte Playlisty a označte zoznamy. Po vytvorení nového zoznamu ho pre aktuálnu skladbu zaškrtnite. V aute otvorte Playlisty. Staršie zoznamy začínajú v poradí knižnice. Nové skladby sa pripájajú na koniec.
- Pri aktívnom spojení ponuka Preferované vozidlo zobrazí dostupné Bluetooth a USB audio výstupy. Výber obmedzí vlastné automatické pokračovanie hudby na situáciu, keď je daný názov dostupný. Ak telefón auto neukazuje, ponechajte všetky vozidlá. Funkcia neblokuje systémové Play.
- V prvom dialógu nastavení zapnite čítanie počasia. Zadajte mesto a po stlačení tlačidla hlasového príkazu sa spýtajte na počasie. Odpoveď používa lokálny hlas jazyka aplikácie. Ak chýba, v nastaveniach syntézy reči telefónu doinštalujte hlas. Pravidelná aktualizácia ostáva tichá.
- Export diagnostiky otvorí systémové zdieľanie. Pred odoslaním skontrolujte obsah. Posledných 50 udalostí obsahuje čas UTC a druh udalosti, bez adries, skladieb, príkazov a polohy.

## Zmena poradia a zálohovanie od verzie 0.3.0
V **Nastavenia → Ďalšie → Správa playlistov → Poradie skladieb** vyberte playlist, skladbu a jej novú pozíciu. Odpojené položky zostávajú v poradí ako nedostupné. Prehrávač použije nové poradie pri ďalšom otvorení playlistu a výbere skladby. Vypnite náhodný režim, ak chcete prehrávať presne v nastavenom poradí.

Pred aktualizáciou od 0.3.0 je možné vybrať **Zálohovať playlisty**. Uložte súbor Cockpit.playlists na súkromné miesto. Obsahuje názvy zoznamov a URI, ktoré môžu prezradiť názvy priečinkov a súborov. Nie je šifrovaný. Hudbu, adresu domova, nastavenia a prístupové oprávnenia neobsahuje. Bežná aktualizácia s rovnakým podpisom zálohu nevyžaduje.

**Obnoviť playlisty** načíta súbor a po potvrdení zlúči zoznamy. Pri rovnakom názve ponechá miestne poradie a na koniec pridá chýbajúce skladby zo zálohy. Zoznamy s odlišným názvom vytvorí. Na novom zariadení nemusia identifikátory skladieb súhlasiť. Po reinštalácii znova povoľte hudbu a vyberte rovnaké priečinky. Načítanie zálohy samo neudeľuje žiadne oprávnenia na čítanie hudby. Formát má limity 8 MiB, 1000 zoznamov a 100 000 položiek celkom.

## Kontrola na emulátore
V GitHub Actions otvorte [Android 15 emulator](https://github.com/Adamcool25/SkodaOctaviaOps/actions/workflows/emulator.yml) a vyberte **Run workflow**. Predvolene sa testuje nová vývojová zostava. Voľba `signed_upgrade` overí kontrolné súčty archívu z vetvy builds a otestuje aktualizáciu podpísanej verzie 0.15.0 na 0.16.0 vrátane zachovania prístupu k hudbe. Používa uložené APK bez prístupu k podpisovému kľúču. Snímky obrazovky a výpisy Androidu nájdete v artefakte `Android-15-check`.

Pre vývojárov je pripravený skript `scripts/emulator-smoke.sh`. Vyžaduje čistý testovací AVD Android 15 (API 35), adb, ffmpeg, Python 3 a Bash. Spúšťajte až po dokončení štartu. Vytvorí dve skúšobné MP3, FLAC a AAC v M4A, udelí prístup k hudbe v AVD a ponechá testovacie dáta v emulátore. Uveďte skutočný identifikátor testovacieho emulátora. Druhé APK je voliteľná staršia verzia na kontrolu aktualizácie.

```sh
ANDROID_SERIAL=emulator-5554 scripts/emulator-smoke.sh /workspace/Cockpit-0.16.0.apk /workspace/Cockpit-0.15.0.apk
```

## Palivo a navigácia od 0.9.0
V **Moje palivo** vyberte produkt (predvolená je Nafta). Cez ★ vyberte stanice a potvrďte OK. Výber zostane uložený v telefóne. Po načítaní cien uvidíte spoločnú cenu raz. Platí pre pobočky s uvedenou cenou okrem označených výnimiek. Ak žiadna suma neprevažuje, uvidíte ceny jednotlivo. Stanice bez ceny možno zobraziť samostatným prepínačom. Obľúbené sú v zozname prvé. Po vyhľadaní polohy môžete prepínať medzi radením podľa ceny a vzdialenosti. Bez polohy sa používa cena.

V **Nastavenia → Ďalšie → Navigácia** vyberte Google Maps, Waze alebo Mapy.com. Týka sa to adresy domova a jednotlivých pobočiek. Pri chýbajúcej aplikácii sa Cockpit pokúsi otvoriť systémový výber. Pred jazdou skontrolujte cieľ v navigácii.

## TANK ONO od verzie 0.4.0
Na telefóne pri parkovaní otvorte **TANK ONO · ceny a stanice**. Použiť môžete aj hlasové povely „Ceník Tank ONO“ a „Kde je nejbližší Tank ONO?“. Modul nie je položkou v hudobnom katalógu Android Auto.

- Cenník otvára [stránku prevádzkovateľa](https://www.tank-ono.cz/cz/index.php?page=cenik) cez zabudované webové zobrazenie bez JavaScriptu a bez lokálnej cache stránok. Aktuálnosť a platnosť pre konkrétnu pobočku overte na webe. Ak sa rozloženie alebo adresa zmení, otvorte oficiálny web a zvoľte Ceník. Modul nepriraďuje celoštátnu cenu najbližšej pobočke.
- **Nájsť najbližšiu stanicu** použije približnú polohu. Aplikácia v telefóne zoradí 47 staníc podľa vzdušnej vzdialenosti a zobrazí prvé tri. Klepnutím na stanicu odovzdáte cieľ do vybranej navigácie. Pri zamietnutí polohy môžete otvoriť mapové vyhľadávanie.
- Súradnice pochádzajú z odkazov na mapy v oficiálnom zozname TANK ONO z 15. 12. 2026. Stred mapy sa môže líšiť od skutočného vjazdu. Zoradenie funguje bez pripojenia, pokiaľ Android poskytne polohu. Nové stanice vyžadujú aktualizáciu zoznamu. Pri chybe súboru je zálohou Overpass s pevnou oblasťou Česka a 24-hodinovým ukladaním dát [© OpenStreetMap contributors](https://www.openstreetmap.org/copyright), ODbL 1.0.
- [Snímka českého rozhrania](docs/fuel.png) pochádza z Robolectric. Pri nedostupnosti mapových dát môžete otvoriť [oficiálny zoznam staníc](https://www.tank-ono.cz/cz/index.php?page=pumpy).

### Ceny podľa stanice od verzie 0.6.0
Tlačidlo **Načítať ceny palív** alebo hlasový povel „Ceník Tank ONO“ otvorí prehľad. Po načítaní klepnite na **Vybrať stanicu** a zvoľte pobočku. Zobrazí sa dátum platnosti z webu aj čas stiahnutia. Aplikácia spracúva známe ikony palív v korunovej tabuľke. Vynechá chýbajúce ceny a neznáme produkty. Ak ste použili aj vyhľadanie najbližšej stanice, v prehľade sa pri presnej zhode názvu objaví jej názov, ak zodpovedá filtru. Inú pobočku môžete vybrať ručne.

Ak zlyhá sieť alebo sa údaje nedajú spoľahlivo prečítať, aplikácia môže ukázať označené staršie údaje najviac 24 hodín od posledného úspešného načítania. Potom ponúkne otvorenie webu bez zobrazovania starých cien. Tlačidlo **Otvoriť cenník TANK ONO** zostáva dostupné aj bez uložených údajov.

Vývojári môžu cez GitHub Actions spustiť **Live fuel sources**. Test stiahne cenník a overí vyhľadávanie pre pevný bod v Prahe. Lokálne sa spúšťa cez `COCKPIT_LIVE_FUEL=true gradle testDebugUnitTest --tests sk.cockpit.LiveFuelTest`. Bežná sada testov pracuje so vzorovými údajmi.

### Test obľúbených počas prehrávania
V úlohe Android 15 emulator vyberte `signed_upgrade`. Testovacia aplikácia kompilovaná iba pre emulátor používa Android UiAutomation na kontrolu aktuálnej skladby a srdca bez zastavenia hudby. Výsledok v artefakte `Android-15-check/live-panel.txt` má obsahovať `LIVE_FAVORITES_OK`. Táto testovacia aplikácia nie je súčasťou Cockpit APK. Úloha Windows USB helper rozbalí priamo vydaný archív a porovná obsah pred testovaním.

### Android Auto na počítači s Windows
Ak chcete pred skúškou v aute použiť kompatibilný telefón s Android Auto a dôveryhodný počítač s Windows x64, rozbaľte [Cockpit-DHU-Windows.zip](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-DHU-Windows.zip). Prečítajte si [český návod](scripts/dhu/CTI-ME.txt). Skript po súhlase stiahne od Googlu Desktop Head Unit 2.1, overí SHA-256 a spustí širokouhlý profil cez spárované ADB (W) alebo USB (U). Podmienky zariadenia a Android SDK musia používanie povoľovať. Telefón musí mať nainštalovaný Cockpit a podporovať projekciu. Na inštaláciu APK do T20S slúži samostatný balík vyššie.

Vývojová vetva testu Android 15 emulator bez voľby signed_upgrade zostavuje aj samostatný test BrowserCheck. Overuje systémový MediaBrowser v kontexte aplikácie na emulátore. Nehodnotí rozhranie hostiteľa vo vozidle.

## Výber nových funkcií
Na [stránke návrhov](https://adamcool25.github.io/SkodaOctaviaOps/#review) označte funkcie, prípadne dopíšte poznámky. Koncept je miestny. Verejné potvrdenie prebieha cez GitHub Issues pod účtom Adamcool25. Zachovajte predvyplnený nadpis aj blok JSON. Každá zmena sa posiela ako nové issue a týka sa iba zmenených položiek. Pri ďalšej práci /goal sa načíta najnovšia voľba pre každé ID. Odoslanie samo nespustí novú reláciu. Alternatívou je vložiť skopírovaný výber priamo do chatu.

## Cesty a parkovanie od 0.10.0
Na telefóne mimo režimu Jazda a projekcie otvorte **Cesty a parkovanie**. V češtine sa tlačidlo volá **Cesty a parkování**. Tieto úkony vykonávajte po zaparkovaní.

- **Kde parkujem** zobrazí posledný uložený bod alebo ponúkne uloženie. Vyžiada si jednorazové meranie polohy. Potvrďte ho až po kontrole presnosti v metroch. Presnosť môžete zmeniť v systémových oprávneniach aplikácie. Meranie staršie ako minúta sa odmietne. Predchádzajúci bod zostane zachovaný do potvrdenia náhrady alebo zmazania. Povel Pešo k autu odovzdá súradnice do Google Maps.
- **Nová cesta** potrebuje názov a cieľ navigácie. Môžete jej priradiť playlist a stanicu. Otvorte uloženú cestu a vyberte jednotlivú akciu, úpravu alebo zmazanie. Spustenie navigácie samo nezapne hudbu.
- Pre predpoveď zadajte mesto odchodu a cieľa, celkové minúty jazdy a prípadne najviac tri rôzne mestá na trase. Čas každej zastávky zadajte v minútach od odchodu. Napríklad pri trojhodinovej ceste môžu mať dve zastávky časy 50 a 110. Výpočet počíta s odchodom teraz a hodinovou predpoveďou [Open-Meteo](https://open-meteo.com/) v čase príjazdu. Skontrolujte názov a krajinu vyhľadaného mesta.
- **Výstrahy počasia** načítajú [MeteoAlarm](https://www.meteoalarm.org/) pre Česko alebo Slovensko. Vyberte oblasť zo zoznamu platných a pripravovaných výstrah. Časy sú v stredoeurópskom pásme s príslušným letným časom. Text udalosti je v jazyku zdroja. Pri chybe spojenia, neúplnej odpovedi alebo dátach starších než tri hodiny aplikácia upozorní na nedostupnosť. Pred cestou sa riaďte aj aktuálnymi pokynmi národnej meteorologickej služby.

## Hlasové povely od 0.11.0
Pri parkovaní otvorte **Nastavenia → Ďalšie → Hlasové povely**. Predvolenú systémovú službu môžete nahradiť režimom **Iba v zariadení**. Vyžaduje Android 12 alebo novší, podporu miestneho rozpoznávania a jazykový balík pre zvolený jazyk povelov. Až po stlačení hlasového tlačidla povoľte mikrofón. Posluch trvá najviac 15 sekúnd. Ak služba alebo jazyk chýba, aplikácia v tomto režime neotvorí sieťový rozpoznávač. Príkazy na počasie, ceny či externé aplikácie môžu aj tak vyžadovať pripojenie.

Vo **Vlastných skratkách** priraďte frázu k akcii, napríklad „moja cesta“ k prehľadu. Ďalším výberom skratku zmeníte alebo zmažete. Zhodná vlastná fráza má prednosť pred vstavaným povelom. Pri porovnaní sa ignoruje veľkosť písmen a diakritika.

V **Cestách** otvorte **Prehľad pred cestou** alebo vyslovte „Prehľad pred cestou“ či „Přehled před cestou“. Vyberte mesto z panelu alebo uloženú cestu. Pre cestu sa berie mesto cieľa a odhad času príjazdu. Zvoľte poradie alebo iba jednu časť. Pri palive si môžete vybrať spoločnú cenu alebo konkrétnu obľúbenú stanicu. Zatvorením prehľadu zastavíte čítanie. Miestny hlas syntézy musí zodpovedať jazyku rozhrania.

## Hudba od 0.12.0
- **Naposledy hrané** v hudobnom katalógu telefónu a Android Auto obsahuje najviac 12 posledných albumov a playlistov. Ukladajú sa lokálne po začatí prehrávania. Nedostupné položky sa v katalógu skryjú. Albumy sú zoskupené podľa názvu.
- Pri parkovaní klepnite na riadok nasledujúcej skladby. **Poradie** ponúkne výber skladby a novej pozície za práve hranou položkou. Vyžaduje dve nasledujúce skladby a vypnuté náhodné prehrávanie. Pri zmene aktuálnej položky počas výberu sa presun zruší. Úprava nemení pôvodný playlist. **Nový playlist** uloží celý front v poradí zoznamu vrátane už prehratých skladieb.
- V **Nastaveniach** môžete zapnúť vyrovnanie hlasitosti. Cockpit spracuje hodnotu REPLAYGAIN_TRACK_GAIN v podporovaných metadátach Media3 (Vorbis, ID3 TXXX, InternalFrame). Záporné hodnoty stíšia hudbu najviac o 24 dB. Kladné hodnoty ani chýbajúce značky nahrávku nezosilnia. Úprava platí len pre prehrávač Cockpitu, súbory na disku sa nemenia.

## Profily a noc od 0.13.0
V **Nastavenia → Ďalšie** vyberte **Profily vodičov**. Pôvodný profil si ponechá vaše doterajšie voľby. Nový profil používa predvolené nastavenia. Každý profil drží vlastnú tému, jazyk, hlasové predvoľby, časy noci, vybraný playlist, obnovu hudby, náhodné prehrávanie, opakovanie a ReplayGain. Zmazanie je dostupné pri výbere neaktívneho vlastného profilu. Profily nie sú zabezpečené účty. Hudobná knižnica, aktuálny front, história, playlisty, skratky, cesty a adresy sú spoločné.

**Automatická noc** je predvolene vypnutá. Nastavte začiatok a koniec v miestnom čase, napríklad 20.00 a 6.00. Pri otvorenom paneli sa čas kontroluje na začiatku minúty. Zmení sa kontrast a stmaví sa panel. Systémový jas ani displej auta sa nemenia.

## Čo uvidíte v Octavii
Android Auto poskytuje vlastnú obrazovku pre hudobné služby. Cockpit cez Media3 odovzdáva katalóg a stav prehrávania. Označenie MBS zodpovedá tomuto režimu. Domovská obrazovka telefónu sa do auta nekopíruje. Na testovanie použite [Google DHU](https://developer.android.com/training/cars/testing/dhu). Širokouhlý profil približuje tvar displeja. Softvér Škody, klimatizáciu, volant a výkon reproduktorov treba overiť priamo v aute.

## Príprava na cestu a aktualizácia od 0.14.0
- [Sprievodca pre Windows 10 a 11 x64](https://raw.githubusercontent.com/Adamcool25/SkodaOctaviaOps/builds/Cockpit-Connect-0.16.0.zip) a [český návod](scripts/windows/connect/CTI-ME.txt). Rozbaľte archív a spustite Cockpit-Connect.cmd. Po súhlase s podmienkami SDK zvoľte W pre Wi-Fi. Pri už spárovanom PC zvoľte A, pri novom párovaní S. IP a port na párovanie a pripojenie sa líšia. U spustí diagnostiku USB. Inštaláciu potvrďte až po kontrole modelu. Po skúške vypnite ladenie. Na spravovanom zariadení postupujte podľa správcu.
- **Nastavenia → Ďalšie → Pred pripojením** ukáže prístup k hudbe, počet položiek, stav prehrávača a či už služba od tejto verzie zaznamenala projekciu. Skontrolujte zvuk prehratím skladby pri parkovaní. Android Auto v aute vykresľuje hudobný katalóg.
- **Nastavenia → Ďalšie → Záloha predvolieb** uloží nastavenia aktuálneho profilu a spoločnú voľbu navigácie a poradia prehľadu. Súbor JSON neobsahuje názvy profilov, adresy, stanice, cesty, hlasové skratky, zvolený playlist ani hudobné súbory. Na druhom zariadení vyberte Obnoviť. Pred potvrdením skontrolujte aktívny profil. Chýbajúce prenosné voľby sa vrátia na predvolené hodnoty. Playlisty majú samostatnú zálohu.

## Tankovanie, audioknihy a karty od 0.15.0
- **TANK ONO → Načítať ceny palív → Koľko zaplatím?** Príklad výpočtu pre 40 litrov po 35 Kč/l je 1 400 Kč. Spoločná cena a súčet sa zobrazia v záhlaví. Odlišná cena má vlastný súčet pri stanici. Bez ceny sa suma neodhaduje. Objem možno zadať s čiarkou alebo bodkou a najviac tromi desatinnými miestami. Vymazať obnoví samotné ceny za liter. Rozhodujú údaje na stojane.
- **Front → Audiokniha** označí aktuálnu nahrávku. Cockpit si priebežne uloží jej pozíciu. Ak počúvate viac súborov, označte každý zvlášť. Na paneli sa objaví návrat o 15 sekúnd pre nahrávky s možnosťou posunu. Zrušiť záložku odstráni zapamätané miesto konkrétneho súboru. Po dohraní začne nahrávka od začiatku.
- **Nastavenia → Ďalšie → Karty panela** umožnia vybrať kartu, posunúť ju alebo skryť. Prehrávač zostáva vždy dostupný. Zmeny potvrďte uložením. Na širokej obrazovke sú prvé dve viditeľné karty vľavo. V režime Jazda sa obnoví pevné rozloženie. Android Auto používa svoju hudobnú šablónu.
- Majiteľ potvrdil prehrávanie v Octavii IV na skoršej inštalácii. [Zostávajúce skúšky v aute](https://adamcool25.github.io/SkodaOctaviaOps/#drive-test) treba vykonať pri parkovaní.
