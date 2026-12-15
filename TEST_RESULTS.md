# 0.7.0

- Lokálne testDebugUnitTest, lintDebug a assembleRelease prešli. 45 testov, 0 preskočených, 0 zlyhaní. Lint 0 chýb a 4 upozornenia (plurál, služba, záloha a konštruktor vlastného prvku). Overené podpisy v2 a v3, zipalign, pôvodný certifikát a versionCode 7. SHA-256 daea1f6fd26b89124cb173b9f02d4791c8818713fa577241780ef02032ef16fa.
- [Tablety s Androidom 8, 13 a 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49556996479) prijali a spustili podpísaný balík bez udelenia oprávnení. Android 13 prijal aj čistú inštaláciu 0.6.0 a následnú aktualizáciu na 0.7.0. Test cez adb na čistom emulátore nepreveril systémovú aplikáciu na inštaláciu súborov v T20S.
- [Open-Meteo](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49514993154) úspešne vrátil predpoveď pre mesto Praha a pevné súradnice v Bratislave. Bez použitia polohy používateľa.
- [Podpísaná aktualizácia a prehrávanie na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49556984794) prešli s dvoma syntetickými MP3. MediaSession potvrdila spustenie, nasledujúcu a predchádzajúcu skladbu, pozadie, pauzu na 6 612 ms a po reštarte pokračovanie z 6 612 ms. Emulátor bežal bez výstupu zvuku. Zvuk z reproduktorov, volant, ChatGPT Voice a reálne auto zostávajú na fyzický test.

# 0.6.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 42 testov, 0 preskočených, 0 zlyhaní. Lint 0 chýb a 3 upozornenia. Overená práca so zálohou, vynechanie chýbajúcich cien, odlíšenie CZK od EUR a poradie staníc pre Prahu a Brno. APK v3 s pôvodným certifikátom, versionCode 6 a zipalign v poriadku. SHA-256 e524ed219830d4bfb4d116a8aa3826ff9ae047aa8ff0aa172a6dc01da18d77f8.

[Živý test](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49505669633) 15. 12. 2026 načítal 47 pobočiek s platnosťou cien od 14. 12. 2026. Všetkých 47 názvov zo súboru malo presnú zhodu v cenníku. Pre testovací bod 50.08, 14.43 vyšla ČS Praha - Štěrboholy. Polohy sú približné stredy mapových odkazov prevádzkovateľa. Presnosť vjazdov, dostupnosť služieb na S24 Ultra a skutočná jazda neboli overené. Overpass vracal chyby, test preto používa zabudovaný zoznam.

# Android 15 na GitHub Actions

[Aktualizácia 0.5.0 na 0.6.0](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49505985028) na API 35 prešla. Test potvrdil obe verzie, zachovanie READ_MEDIA_AUDIO, dve testovacie MP3 v MediaStore, aktívnu obrazovku a mediálnu reláciu. Bez overenia počuteľného zvuku a projekcie v aute.

[Čistá inštalácia vývojovej zostavy](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49500151564) prešla na API 35 s KVM. MediaStore evidoval obe syntetické MP3 ako hudbu. Po reštarte aplikácie kontrola potvrdila aktívnu obrazovku a mediálnu reláciu sk.cockpit. Test neoveruje prehrávanie zvuku, playlisty, Android Auto ani fyzický telefón.

[Aktualizácia podpísaných APK](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49500803154) prešla na API 35. Kontrolné súčty sedeli. Android hlásil pred aktualizáciou 0.4.0 a po nej 0.5.0. Oprávnenie READ_MEDIA_AUDIO zostalo udelené. Po spustení bola obrazovka aplikácie aktívna a systém evidoval mediálnu reláciu.

# 0.5.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 38 testov, 0 preskočených, 0 zlyhaní. Šesť testov navyše overilo dve orientácie cenových tabuliek, odkazy, jednotky, konflikty, vek uložených údajov a chybné hodnoty. Iba vzorové dáta. Živé ceny neboli dostupné. Lint 0 chýb a 3 upozornenia. Podpis APK v3 overený, rovnaký certifikát, versionCode 5, zipalign prešiel. SHA-256 APK ba1737e62b71223479160af3f98d3843130dfe7063bf1a9ab1698f3ff7b8a927.

# 0.4.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 32 testov, 0 preskočených, 0 zlyhaní. Sedem nových testov modulu TANK ONO vrátane vzorových bodov a plôch, poradia, deduplikácie, cache, chýb, obmedzenia domén, hlasových príkazov, náhradných máp a českého zobrazenia. Lint 0 chýb a 3 upozornenia. Podpis APK v3 zhodný s predchádzajúcimi verziami, zarovnanie overené. SHA-256 APK 3636e124b9cfd373f28e3bf469a0014ec3d25e38131a86ac6d3556738938696c. Web prevádzkovateľa a Overpass v cloude HTTP 403. Bez testu aktuálnych cien a súradníc živých staníc, S24 Ultra a auta.

# 0.3.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 25 testov, 0 preskočených, 0 zlyhaní. Overené načítanie starých množín skladieb, nové poradie cez callbacky Media3, zlúčenie zálohy vrátane odpojených URI, odmietnutie neúplných a nadbytočných dát. Robolectric simuloval chýbajúci ChatGPT aj dostupný launcher v balíku com.openai.chatgpt a požiadavku na české rozpoznávanie s preferenciou offline. Živý ChatGPT ani rozpoznávanie reči sa nespúšťali. Lint 0 chýb, 3 upozornenia (skloňovanie, export mediálnej služby, kompatibilita pravidiel prenosu). Overený podpis v3 s pôvodným certifikátom, zipalign, aapt, versionCode 3. SHA-256 APK 7a76909f7a3612e67bc86bf7ae64e7e0aeeb05a57350b50a745c8a52f971525a.

# 0.2.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 19 testov, 0 preskočených, 0 zlyhaní. Navyše oproti 0.1.0 sa overil životný cyklus playlistov, simulovaný výber albumu cez callback služby, limit záznamov, simulovaný SAF priečinok, český dialóg a neprítomný výstup. Doplnená česká predpoveď. Lint 0 chýb, 3 upozornenia (skloňovanie počtu, export služby, pravidlá prenosu pred Androidom 12). apksigner verify potvrdil v3 a zhodu certifikátu s 0.1.0. zipalign -c 4 prešiel. aapt potvrdil sk.cockpit a versionCode 2. SHA-256 APK 35ccea5ffc7a685f3e1feace1823056b51a711b6456aa2a0482535df6f97890a. Reálny USB disk, syntéza reči, aktualizácia, Android Auto, Samsung, živá predpoveď a hardvérové testy stále čakajú.

# 0.1.0 · 14. 12. 2026
Gradle 8.11.1, JDK 21, Linux. testDebugUnitTest, lintDebug a assembleRelease úspešné. V cloude sa Robolectric SDK 35 načítal z lokálnej kópie overenej SHA-512. 13 testov, 0 zlyhaní, 0 preskočených.
- 5 JVM testov pravidiel hlasu a rozhodnutí o obnovení.
- 8 Robolectric testov API 35. Úvodný dialóg a odmietnutie sprievodcu, vykreslenie oboch orientácií, simulovaný MediaStore a členenie knižnice, obnovenie radu a pozície, platná a poškodená predpoveď, zmena indexu a playWhenReady v ExoPlayer. Posledný test neoveruje dekódovanie ani počuteľný zvuk. Pri simulácii chýba systémová služba media_metrics.
- Lint 0 chýb, 9 upozornení (7 texty v kóde, export mediálnej služby, pravidlá zálohy). Kompilátor upozorňuje na staršie API.
- apksigner verify potvrdil v3, zipalign -c 4 prešiel, aapt potvrdil sk.cockpit, SDK 29–35 (min/target), versionCode 1 a Dashboard. SHA-256 APK 4ec9be123aeca3f9393491e50f79f2a731788db5e880f013ba9f39903c05f394. SHA-256 certifikátu dbf71b4e5b65e3fe2cfa760ddb83158382b073750909bceda053de8f0fe00b3c.
- Živý dotaz Open-Meteo bol v cloude odmietnutý HTTP 403. Bez testu zariadenia, emulátora Android SDK (chýba KVM), DHU a GitHub Actions. Zostávajú scenáre v NEXT_STEPS.md.

## Pokus na emulátore Android SDK pre 0.3.0
Android 15 AOSP v softvérovom režime na tomto hostiteľovi ohlásil boot po 695 sekundách, ADB fungovalo. Pri inštalácii východiskovej 0.2.0 sa reštartoval system_server, následne PackageManager hlásil nedostupný StorageManager. Ani po predĺžení systémového limitu na dočasnom AVD sa neudržalo dostupné emulované úložisko. Test aktualizácie 0.3.0, prehrávanie a kontrola relácie na tomto AVD sa preto neuskutočnili. Emulátor bol zastavený. Workflow emulator.yml má overenú syntax YAML a skript kontrolu bash -n, na GitHub Actions zatiaľ nebežali. DHU, hardvér a živé služby zostávajú otvorené.

## Diagnostika inštalácie cez Windows
[Kontrola na Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49559525457) overila prijatie správneho APK a odmietnutie poškodenej kópie, stiahnutie a hash oficiálnych Platform Tools 37.0.3 a spustenie adb version. Test so simulovaným výstupom overil zhodu T20S, odmietnutie iného modelu a zobrazenie iba kódu pri chybe nedostatku miesta. Táto chyba bola testovací príklad. Na skutočnom tablete ešte kód nepoznáme. ZIP overený cez CRC, obsah APK porovnaný so súborom vo vetve builds. Kontroly Gradle testDebugUnitTest, lintDebug a assembleRelease prešli s využitím cache.

Pri pokuse cez prehľad stiahnutých súborov sa emulátor API 33 vrátil do správcu pred potvrdením. Pri otvorení priečinka Download cez interné úložisko sa systémový inštalátor otvoril a ukázal úvodné upozornenie. [Posledný test používateľského rozhrania](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49561191219) prešiel na emulovanom tablete s Androidom 13. Po kontrole SHA-256 systémový inštalátor prijal APK 0.7.0, ponúkol otvorenie a test potvrdil aplikáciu v popredí. Z týchto pokusov nemožno určiť príčinu zlyhania po potvrdení na T20S.
