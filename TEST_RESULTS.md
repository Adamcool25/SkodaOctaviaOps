# 0.15.0

- Používateľ potvrdil na skoršej inštalácii zobrazenie katalógu a prehrávanie hudby v reálnej Octavii IV. Volant a obnovenie po odpojení zatiaľ neskúšal. Presná verzia APK pri skúške neznáma. Na Galaxy a v aute ostáva overiť aktuálnu verziu. Živý obraz DHU stále chýba.
- Všetkých 111 miestnych testov prešlo bez vynechaní. Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Lint 0 chýb a 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overené desatinné hodnoty a zaokrúhľovanie, samostatné záložky, návrat po prepnutí skladby a zachovanie pevného režimu Jazda pri skrytých kartách.
- Balíček sk.cockpit, versionCode 19, 4 147 837 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK, latest.json a sprievodcu stiahnutých z GitHubu. SHA-256 APK `912e7d3ca94744c5d0c4e5395a69a6e2c1fb3701dd4c6726346bc6980f46e2ac`.
- Prešlo generovanie webu, kontrola rozhodnutí, simulované odoslanie voľby a overenie histórie, odkazu na sprievodcu a príkazu pre Wi-Fi pri šírkach 320, 390, 768 a 1280 px.
- [Živý cenník TANK ONO](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49889022551) z 16. 12. 2026 sa spároval so všetkými 47 stanicami. Pri každom zo siedmich produktov bola jedna cena na staniciach, ktoré ju uvádzali. Nafta 37,50 Kč/l a Natural 95 35,90 Kč/l na 47 staniciach. Ide o ceny z času overenia.
- [Počasie](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49889029228) pre Prahu, Bratislavu a Brno aj spracovanie zdrojov MeteoAlarm pre SR a ČR úspešné.
- [GitHub CI](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888837208) a [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888841006) prešli vrátane kontroly sťahovania a simulovaných stavov ADB.
- [Inštalácie a spustenie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888846865) prešli na emulátoroch. Príprava API 33 sa musela zopakovať pred inštaláciou. [Otvorenie APK cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888856997) tiež prešlo.
- [Aktualizácia 0.14.0 → 0.15.0 cez ADB na Androide 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888835773) zachovala prístup k hudbe. Pôvodná aj obnovená pozícia 10 117 ms. [Čistá inštalácia vývojovej zostavy a prehliadanie katalógu MediaBrowser](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49888862259) úspešné.

# 0.14.0

- Všetkých 104 miestnych testov prešlo bez vynechaní. Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Lint 0 chýb a 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overená prenosnosť a obmedzenie zálohy, odmietnutie chybných hodnôt bez čiastočného zápisu a pamäť projekcie po odpojení.
- Balíček sk.cockpit, versionCode 18, 4 139 645 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK, latest.json a sprievodcu stiahnutých z GitHubu. SHA-256 APK `c0313c9e334fdade562aaa46be420423afae00fe7e595e99325ff7e6b831e857`.
- Stránka prešla generovaním, kontrolou rozhodnutí, simulovaným odoslaním voľby a kontrolou histórie, odkazu na sprievodcu a príkazu pre Wi-Fi pri šírkach 320, 390, 768 a 1280 px.
- Bez fyzického testu zostáva párovanie, pripojenie a inštalácia cez sprievodcu na S24 Ultra a T20S, obnovenie zálohy medzi zariadeniami, živé DHU a zvuk v aute.
- [GitHub CI](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49887274335) a [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49887278752) prešli vrátane overenia stiahnutého balíka a 7 simulovaných prípadov ADB (mDNS, IP, USB, nesprávny režim, chýbajúce povolenie, offline, dve zariadenia).
- [Inštalácie a spustenie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49887284297) a [cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49887290136) prešli na emulátoroch.
- [Aktualizácia 0.13.0 → 0.14.0 na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49887271860) cez ADB zachovala oprávnenie na hudbu. Pauza 9 300 ms, obnovenie 9 325 ms.

# 0.13.0

- Všetkých 99 miestnych testov prešlo bez vynechaní. Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Lint 0 chýb a 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overené hranice času cez polnoc, zachovanie projekcie pri zmene panelu, pôvodné nastavenia vodiča, zmazané playlisty a ochrana aktívneho profilu.
- Balíček sk.cockpit, versionCode 17, 4 139 645 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK, latest.json a ZIP pre DHU stiahnutých z GitHubu. SHA-256 APK `2af029e172996d59384c1e332369dbda220d91ea95b62ac29f52906a96363048`.
- [Kontrola DHU Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885047282) overila stiahnutie a hash nástrojov Google, prítomnosť širokého profilu, podporu USB a ADB a spustenie adb version. Linux DHU 2.1 s ovládačom SDL dummy načítal config/default_wide.ini a pokúsil sa pripojiť k 127.0.0.1 na porte 5277. ADB v cloude nemá telefón. Živý obraz, zvuk a prepojenie cez Wi-Fi zostávajú neoverené.
- Stránka prešla generovaním, kontrolou rozhodnutí, simulovaným odoslaním voľby a kontrolou histórie, plánu a príkazu pre Wi-Fi pri šírkach 320, 390, 768 a 1280 px.
- [GitHub CI](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885322927) a [Windows bez telefónu](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885326845) úspešné.
- [Inštalácie a spustenie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885333032) a [cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885338433) prešli na emulátoroch.
- [Aktualizácia 0.12.0 → 0.13.0 cez ADB na Androide 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885320101) zachovala prístup k hudbe. Pôvodná aj obnovená pozícia prehrávača 9 051 ms.
- [Nasadenie prehľadu](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49885715309) vrátane návodu pre DHU úspešné. Overená zhoda index.html s vetvou gh-pages.

# 0.12.0

- Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Všetkých 93 miestnych testov prešlo, bez vynechaní. Lint 0 chýb, 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overená história vrátane limitu a odstránených playlistov, zmena poradia, odmietnutie presunu pri zmene skladby, obnovenie ručného poradia a spracovanie hodnôt ReplayGain vrátane ID3 a Vorbis.
- Balíček sk.cockpit, versionCode 16, 4 131 453 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK a latest.json stiahnutých z GitHubu. SHA-256 `97bce9956e0f3e634367c5c68a43d2df7acda55367d472efd456f5f148b5fad8`.
- Prešlo generovanie stránky, kontroly rozhodnutí, simulované odoslanie voľby a overenie histórie, plánu a príkazu pre Wi-Fi pri šírkach 320, 390, 768 a 1280 px.
- Bez fyzického testu zostáva počuteľná úroveň zvuku s rôznymi značkami, vlastná knižnica používateľa, Galaxy S24 Ultra, T20S, DHU a skutočná Octavia IV.
- [GitHub CI](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817224996) a [Windows bez telefónu](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817229351) úspešné. Na emulátoroch prešli [inštalácie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817234910) aj [inštalácia cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817242623).
- [Aktualizácia 0.11.0 → 0.12.0 na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817223542) prešla, pauza 9 408 ms, obnovenie 9 430 ms. [Čistá vývojová inštalácia a MediaBrowser](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49817249460) po opakovaní prípravy nástrojov overila aj položku recent. MediaBrowser nekontroluje výsledné rozloženie obrazovky Android Auto.
- Používateľ doložil v Octavii IV zobrazenie katalógu Cockpitu cez Android Auto vrátane skladieb, interpretov, priečinkov a playlistov. Verzia APK, ovládanie z volantu a zvuk nie sú zo snímok určiteľné. Snímky ani obsah knižnice nezverejňujeme.

# 0.11.0

- Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Všetkých 86 miestnych testov prešlo, bez vynechaní. Lint 0 chýb, 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Robolectric overil žiadosť o mikrofón a odmietnutie bez otvorenia externej služby, spracovanie skratiek, výber cesty a ručný návrat po ChatGPT. Testy pokrývajú obe poradia čítania, samostatné časti a spoločnú aj chýbajúcu cenu.
- Balíček sk.cockpit, versionCode 15, 4 127 357 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK a latest.json stiahnutých z GitHubu. SHA-256 `ef7d97db99612e3a9630dd7a25ad5f333ec10936a5a6c6f856bf6e2c282617f3`.
- Generovanie stránky, kontrola rozhodnutí a simulované odoslanie voľby v prehliadači prešli. História, plán a príkaz pre Wi-Fi skontrolované pri šírkach 320, 390, 768 a 1280 px.
- Bez fyzického testu zostáva kvalita mikrofónu, dostupnosť českého a slovenského modelu na S24 Ultra, výslovnosť a súbeh s hudbou, aktualizácia spustená z Cockpitu, DHU a Octavia IV.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49815062136) overil pomocníkov S24 aj T20S bez fyzického zariadenia.
- [GitHub CI](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49815057537), [inštalácia a spustenie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49815069972) a [inštalácia cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49815079695) úspešné. Inštalačné skúšky prebehli na emulátoroch.
- [Aktualizácia 0.10.0 → 0.11.0 cez ADB na Androide 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49815055013) zachovala prístup k hudbe. Pôvodná aj obnovená pozícia prehrávača 8 803 ms.

# 0.10.0

- Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Všetkých 81 miestnych testov prešlo, bez vynechaní. Lint 0 chýb, 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overené poradie a hranice časov zastávok, výber hodiny, neúplné a staré výstrahy, vek polohy, odkaz pre pešiu trasu aj zmazanie cez dialóg.
- [Živé overenie](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49811782777) na GitHub Actions cez Robolectric skontrolovalo Prahu, Bratislavu, Brno o dve hodiny a zdroje MeteoAlarm. Pri skúške mal slovenský zdroj 72 oblastí, český 0. Ide o údaje v čase testu.
- Balíček sk.cockpit, versionCode 14, 4 119 165 bajtov. Overené zipalign, podpisy v2/v3, pôvodný certifikát a zhoda APK stiahnutého z GitHubu. SHA-256 `58eb24b0463a6eba1566ff809abffc934cded793fb385a7fad5ffcb7eda673f6`. [Oba pomocné balíčky Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49812550454) prešli skúškou bez telefónu.
- Neoverené zostávajú meranie polohy na reálnom parkovisku, pešia navigácia, aplikácie v S24 Ultra, aktualizácia spustená z Cockpitu, DHU a fyzická Octavia IV.
- [Inštalácie a spustenie API 26, 33, 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49812556242) a [otvorenie cez správcu súborov Androidu 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49812561835) prešli na emulátoroch.
- [Prechod 0.9.0 → 0.10.0 cez ADB na Androide 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49812544806) zachoval oprávnenie na hudbu. Prehrávač obnovil pozíciu 8 774 ms, rovnakú ako pred zastavením.

# 0.9.0

- Lokálne prešlo 73 testov, žiadne preskočené. Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. Lint hlási 0 chýb a 6 upozornení (ExportedService, ViewConstructor a štyri SetTextI18n). Overená zhodná identita podpisu, zipalign, v2/v3, verzia 13 a SHA-256 `9c68d687e8552aa8553a6d2a4928952e0e836d01f1493d6daa4e6fa9f2ee1a77`. Stiahnuté APK je identické s lokálnou zostavou.
- Testy pokrývajú spoločnú cenu, výnimky, chýbajúcu cenu, radenie s obľúbenými, zobrazenie uloženého výberu, formát odovzdávania adries a súradníc. Prijatie cieľov vo Waze, Google Maps a Mapy.com, inštalácia cez tlačidlo aktualizácií, skutočný telefón a vozidlo ešte čakajú na overenie.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810044402) a [inštalácia v emulátoroch API 26, 33 a 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810050293) prešli. Web overený v Chromiu od 320 po 1280 px. Otestované uloženie miestneho konceptu aj simulovaná synchronizácia.
- [Živý cenník](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810058693) s platnosťou od 15. 12. 2026 sa priradil všetkým 47 pobočkám. Prvý pokus rozšíreného testu nedostal úplnú tabuľku cien. Dostupnosť webu sa môže meniť.
- [Opakovaný test](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810329196) potvrdil jednu cenu pre každý zo siedmich produktov. Počet staníc s cenou bol 47 pre Naftu a Natural 95, 44 pre Natural 98, 40 pre Naftu Plus, 39 pre AdBlue, 12 pre LPG a 4 pre Natural 95 Plus.
- [Inštalátor správcu súborov API 33](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810054235) prijal podpísané APK.
- [Aktualizácia 0.8.4 → 0.9.0 na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49810038327) prešla cez adb install -r vrátane kontroly zachovania oprávnenia k hudbe a prehrávania. Pauza aj obnovenie pozície boli na 9 237 ms.

# 0.8.4
- 16. 12. 2026 na revízii fa77233 prešli štyri integračné skúšky so živými zdrojmi. [TANK ONO](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49808871271) priradil všetkých 47 staníc k cenníku platnému od 15. 12. 2026 bez chýbajúcich názvov. [Open-Meteo](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49808877649) vrátilo českú predpoveď pre Prahu podľa názvu a slovenskú pre Bratislavu podľa súradníc. Testy bežali cez Robolectric v GitHub Actions.
- [Android 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49806551041) na emulátore úspešne aktualizoval podpísanú 0.8.3 na 0.8.4 cez ADB. Prístup k hudbe zostal povolený, prešli aj skúšky prehrávania. Používateľ hlási zlyhanie bežného inštalátora na telefóne, príčinu zatiaľ nepoznáme.
- [Android 13 cez správcu súborov](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49807319448) prešiel po oprave testu, ktorý pôvodne vybral 0.8.3. [Inštalácie na API 26, 33 a 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49807825552) tiež prešli. Výsledok neurčuje príčinu odmietnutia APK na Samsungu.

- Gradle offline testDebugUnitTest lintDebug assembleRelease úspešné. 68 testov bez zlyhaní a vynechaní. Lint 0 chýb, 2 upozornenia (ExportedService a ViewConstructor).
- Testy pokrývajú kontrolu verzie a podpisu, odlišný balíček, chybný formát údajov, výpočet SHA-256, jazyk, označenie aktualizácie v nastaveniach a obmedzenie URI na priečinok aktualizácií. APK a latest.json z raw.githubusercontent.com sú identické s lokálnymi súbormi. Zipalign, podpisy v2/v3 a zhodný pôvodný certifikát overené. Verzia 12, 4 102 725 bajtov, SHA-256 `22eca6d9137781ec560768ed81889620b31c6243edcbc3d55f3b54669cb7e87d`.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49806556452) overilo oba balíčky a simulované zariadenia. Používateľ potvrdil 0.8.3 na S24 Ultra cez ADB po Wi-Fi. Test 0.8.4 na fyzickom telefóne a v Octavii, DHU aj úplný prechod cez nové tlačidlo na ďalšie vydanie zostávajú otvorené.

# 0.8.3

- Pred opravou simulovaný návrat projekcie po otvorení ChatGPT znovu zapol prehrávanie napriek očakávanej pauze. Po oprave prešlo všetkých 61 lokálnych testov bez zlyhaní a vynechaní. Medzi novými testami sú návrat po odpojení, ručná pauza, vypnutá automatika, nedostupný výstup, otvorenie ChatGPT po odpojení a zrušenie obnovy počas čakania. Robolectric volá obsluhu pripojenia služby a simuluje cieľovú aplikáciu. Nejde o fyzické pripojenie ani hovor cez ChatGPT Voice.
- Prešli assembleRelease a lintDebug s 0 chybami a 2 upozorneniami. Balík sk.cockpit, versionCode 11, 4 098 573 bajtov, SHA-256 `9fb60c8c33f139e9319a6b935fdf727563e8255d4469a65381af22ac90b601f3`. Overený zipalign, v2 a v3, pôvodný podpisový certifikát a zhoda APK a oboch archívov 0.8.3 s objektmi na GitHube. Zdrojový ZIP je zo zmeny 359f687.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49647011805) overil ZIP s návodom, kontrolný súčet APK, správanie pri poškodení, simulovaný model a kód chyby aj voľbu USB v nástroji DHU. [Tablety](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49647018213) na API 26, 33 a 35 prijali APK a spustili aplikáciu. [Systémový inštalátor API 33](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49647006232) prijal súbor v Download. Osobitne prešla aktualizácia z 0.8.2 cez adb.
- [Podpísaná aktualizácia 0.8.2 na 0.8.3 na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49647001606) zachovala prístup k hudbe. Prešli obľúbené, Jazda, pozadie, obnovenie pozície po reštarte (9 448 ms pred a 9 456 ms po), krátke prerušenie a návrat zvuku, MP3, FLAC a AAC pri vypnutom displeji a odmietnutie cudzej aplikácie pri pripojení ku katalógu. Emulátor bežal bez reproduktorov. Výdrž batérie, skutočné pripojenie auta, T20S, S24 Ultra a Octavia IV zatiaľ neboli overené.

# 0.8.2

- 55 lokálnych testov bez zlyhaní, chýb a preskočených prípadov. Prešli testDebugUnitTest, lintDebug, assembleRelease, assembleDebug a assembleDebugAndroidTest. Lint hlási 0 chýb a 2 upozornenia. Testy rozlišujú povoleného klienta, cudziu aplikáciu a dočasnú identitu bez príkazov knižnice.
- APK sk.cockpit má versionCode 10, veľkosť 4 098 573 bajtov a SHA-256 `cf11d8d612c55de41b6a24a8eaa2937b6ed22fc4fa25fcdca432af394b9d92cb`. Overený zipalign, podpisy v2 a v3 a pôvodný certifikát. Archív zdrojov je zo zmeny 9d2e0b1. Identifikátory objektov APK a oboch ZIP vo vetve builds sa zhodujú s lokálnymi súbormi.
- [Prvý pokus pred opravou](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49643895522) skončil vypršaním času. Media3 1.6.1 pri naviazaní android.media.browse.MediaBrowserService najskôr volá onGetSession so zástupnou identitou. Pôvodný filter jej vrátil null. Novšie overenie v onConnect dostane informácie o skutočnom klientovi.
- [Windows DHU](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49644323073) potvrdil stiahnutie, SHA-256, rozbalenie a dostupnosť režimu USB vo výpise programu Google. V Linuxe sa spustil DHU 2.1 s profilom 720p bez grafického výstupu. Pokus o spojenie na localhost:5277 skončil bez servera telefónu. Projekcia, zvuk, volant, inštalácia na T20S, S24 Ultra a skutočná Octavia IV zostávajú neoverené.

- [Opravená vývojová verzia na Android 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49645133695) dokončila BrowserCheck. Android MediaBrowser získal päť požadovaných sekcií, našiel všetky štyri testovacie skladby, album, interpreta a obľúbené. Android MediaController spustil položku 660 vybranú z albumu, prešiel na 770, pozastavil ju a vyhľadal a spustil 440 cez playFromSearch. Tento test používa identitu aplikácie a syntetické médiá. Neoveruje rozpoznávanie hlasu ani Android Auto v aute.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49645503635) overil distribuovaný archív T20S pre 0.8.2, zhodu APK, kontrolu poškodenia, nástroje Google a simuláciu kódu pri chybe inštalácie.
- [Podpísané APK na emulovaných tabletoch](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49645507543) sa nainštalovalo a spustilo na API 26, 33 a 35. Na [API 33](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49645499392) prešla aj cesta cez systémové Súbory, priečinok Download a potvrdenie inštalácie a samostatne aktualizácia 0.8.1 na 0.8.2.
- [Podpísaná aktualizácia 0.8.1 na 0.8.2 na Android 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49645494035) zachovala oprávnenie na hudbu. Prešli obľúbené počas prehrávania, Jazda, pozadie, obnovenie po reštarte (9 005 ms pred a 9 012 ms po), krátke prerušenie a návrat zvuku, MP3, FLAC a AAC so zhasnutým displejom. Samostatná aplikácia bez privilégií dostala zamietnutie pripojenia ku katalógu. Test používal emulátor bez fyzického zvukového výstupu.

# Dodatočné overenie 0.8.1

- Po pridaní dvoch testov pre poradie prehrávania lokálne prešlo 53 testov bez zlyhaní a preskočených prípadov, lintDebug s 0 chybami a 2 upozorneniami a assembleRelease. Výber spustil zobrazenú skladbu. Keď sa pred potvrdením zmenilo poradie, pôvodná pozícia nespustila inú skladbu.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49643042489) rozbalil priamo Cockpit-T20S-USB-0.8.1.zip z vetvy builds. Overil kontrolný súčet archívu, jeho obsah, zhodu APK so samostatným súborom a skriptu aj návodu so zdrojmi. Prešiel test nástrojov Google, odmietnutie poškodenej kópie APK a simulovaná kontrola modelu a chybového kódu. Fyzický T20S nebol pripojený.

- [Emulátor Android 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49642772335) po aktualizácii podpísanej aplikácie z 0.7.0 na 0.8.1 overil počas prehrávania pridanie 440 do obľúbených, prechod na neoznačenú 660, návrat na označenú 440 a odstránenie označenia. Pri každom kroku vyžadoval názov skladby aj tlačidlo pauzy. MediaSession potvrdila prehrávanie pred a po scenári. Test čítal aktuálne okno cez UiAutomation bez čakania na zastavenie posuvníka. Staršie neúspešné výsledky nižšie sú zachované pre porovnanie.
- Prešla aj Jazda, pozadie, obnovenie po reštarte (9 408 ms pred reštartom, 9 430 ms pri kontrole), prerušenie a návrat zvuku, MP3, FLAC a AAC pri vypnutom displeji. Výstup zvuku emulátora bol vypnutý. Kód aplikácie a APK sa nezmenili.

# 0.8.1

- Lokálne testDebugUnitTest, lintDebug a assembleRelease prešli. 51 testov, 0 preskočených, 0 zlyhaní. Lint hlási 0 chýb a rovnaké 2 upozornenia ako v 0.8.0. Nový test overil obľúbené skladby pred aj po zmene skladby na pozadí a návrate na panel.
- APK má 4 098 573 bajtov, versionCode 9 a SHA-256 `7617c69c9780b6fa02365489f4992600463cf19a95b65ad084d868a486188955`. Prešiel zipalign aj overenie v2 a v3 s pôvodným certifikátom. Zdrojový ZIP pochádza z 6d83f8f. APK a oba archívy majú na GitHube rovnaké identifikátory objektov ako v lokálnom repozitári.
- [GitHub Actions](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641615524) potvrdili zostavenie a testy. [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641624530) overil skript, odtlačky aj simulovaný model a chybový kód bez fyzického USB pripojenia.
- [Emulované tablety](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641629377) spustili 0.8.1 na API 26, 33 aj 35. Na [API 33 v aplikácii Súbory](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641618281) prešla inštalácia z priečinka Download cez systémové potvrdenie a osobitne aj aktualizácia 0.7.0 na 0.8.1 cez adb.
- [Pôvodný test](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641612719) počas prehrávania opäť nevidel srdce. [Nový test API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49641698337) na rovnakom podpísanom APK vyžadoval nový výpis UI pri každom klepnutí. Pri pozastavenej hudbe overil pridanie aj odstránenie skladby z obľúbených. V režime Jazda skontroloval titul, neprítomnosť ponúk a dotykové spustenie aj pauzu. Po návrate do prehľadu pridal skladbu k obľúbeným. Pozícia po reštarte bola zhodná na 9 633 ms. Prešlo prerušenie a obnovenie zvuku aj MP3, FLAC a AAC pri vypnutom displeji. Srdce počas nepretržitého prehrávania v prehľade treba ešte overiť.
- Emulátor bežal bez reproduktorov. T20S, Galaxy S24 Ultra, DHU a Octavia IV zatiaľ neboli dostupné na reálne overenie.

# 0.8.0

- Lokálne testDebugUnitTest, lintDebug a assembleRelease prešli. 50 testov bez zlyhaní, chýb a preskočených prípadov. Lint hlási 0 chýb a 2 upozornenia pre exportovanú mediálnu službu a konštruktor Timeline. [Overenie zostavy na main](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640341660) prešlo.
- APK má 4 094 477 bajtov, versionCode 8 a SHA-256 `19221987cd9eac1d391fc5f8011011c7eeb2262f3395e615ea8704e06664dee5`. Overený pôvodný certifikát, podpísanie v2 a v3, zipalign aj zhoda súborov APK a oboch ZIP na GitHube. Zdrojový ZIP je zo zmeny ae546a2. Následné zmeny pre testovanie a dokumentáciu nemenia aplikáciu.
- [Tablety s Androidom 8, 13 a 15](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640354013) prijali a spustili APK na emulátoroch cez adb. Na [Androide 13](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640344253) prešla aj inštalácia cez Download a systémový inštalátor a následný samostatný test aktualizácie 0.7.0 na 0.8.0.
- [Windows](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640348831) potvrdil kontrolu správneho a poškodeného APK aj nástrojov Google. Výber modelu a zobrazenie chyby inštalácie testoval simulovaný príkaz adb.
- Živé testy získali [predpovede pre Prahu a Bratislavu](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640516157) aj [ceny pre všetkých 47 staníc TANK ONO](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640521559).
- Robolectric overil vynútenie režimu Jazda pri simulovanej projekcii, uloženie ručnej voľby, skrytie ovládacích prvkov a zbalenie predpovede. Snímky v docs znázorňujú rozloženie a používajú testovacie dáta.
- [Podpísaná aktualizácia na API 35](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640338271) zachovala prístup k hudbe. Po reštarte sa zhodovala pozícia 6 790 ms. Dočasné prevzatie zvuku druhou aplikáciou vyvolalo pauzu a následné pokračovanie pri 8 697 ms. Pri vypnutom displeji prešli zmeny skladby, postup pozície, pauza a obnovenie pre MP3, FLAC a AAC v M4A pomocou systémových povelov mediálnej relácie.
- [Rozšírený test](https://github.com/Adamcool25/SkodaOctaviaOps/actions/runs/49640455388) nenašiel srdce po prepnutí skladby. Výpis UI ukazoval prázdny prehrávač napriek aktívnej relácii. Pôvodný test opakovane používal jeden súbor XML, preto samotný výsledok nerozlišuje starý výpis od chyby panelu.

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
