# Škoda AI Cockpit · 0.16.0

Cockpit ONO pro Android Auto

[Otevřít web](https://adamcool25.github.io/SkodaOctaviaOps/) · [Jak spustit Cockpit v autě](https://adamcool25.github.io/SkodaOctaviaOps/#auto)

[**Stáhnout APK**](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.16.0.apk)　·　[Interaktivní web ke stažení](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/main/site/index.html)　·　[Výsledky testů](../TEST_RESULTS.md)

[Schválit funkce a doplnit poznámky](https://adamcool25.github.io/SkodaOctaviaOps/#review)

## Návrhy dalších verzí

### 1.0.0 · Ověření v Octavii IV (Čeká na test)

Hudba v Octavii hrála. Další zkoušky proběhnou se zaparkovaným autem.

- Prověřit ovládání z volantu a hlasitost při přerušení.
- Změřit výdrž a ověřit návrat k hudbě po odpojení.

Výsledky z emulátoru doplnit měřením na skutečném zařízení.

Verze 1.0 počká na zkoušku s Galaxy S24 Ultra a skutečnou Octavií IV. Hudba v autě hrála. Zbývá ověřit ovládání z volantu, návrat hudby po připojení a výdrž baterie. Pořadí i obsah verzí se mohou změnit.

## Na čem pracuji

Stav k 16. 12. 2026

**Cockpit ONO v Android Auto** · Čeká na test

V DHU na Windows už funguje hudební katalog vedle mapy. Teď v nabídce aplikací zkontroluj samostatnou položku Cockpit ONO a předání cíle do navigace.

**Průvodce pro Windows** · Čeká na test

Rozbal ZIP a spusť Cockpit-Connect.cmd. W spustí připojení přes Wi-Fi, U zkontroluje USB. Na telefonu, který už je spárovaný, vyber po W možnost A. [Stáhnout průvodce Wi-Fi a USB](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-Connect-0.16.0.zip)

**24 původně schválených funkcí v aplikaci a nástrojích** · Hotovo

Nově můžeš přesouvat karty telefonu, počítat cenu tankování a ukládat záložky audioknih. Ověření na telefonu a v autě pokračuje.

**Aktualizace na Galaxy S24 Ultra** · Čeká na test

Instalaci na Galaxy už majitel potvrdil. Verze 0.16.0 čeká na vyzkoušení. Návod pro Wi-Fi najdeš níže. [Stáhnout pro Galaxy S24 Ultra](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-S24-USB-0.16.0.zip)

**Instalace na tabletu T20S** · Čeká na test

Na Androidu 13 v emulátoru instalace prošla. K určení příčiny na tabletu chybí kód chyby z USB instalátoru. [Instalátor pro Windows](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-T20S-USB-0.16.0.zip)

**Přehrávání v Octavii IV** · Hotovo

V autě se podařilo otevřít hudební katalog Cockpitu a přehrát skladbu. Číslo testované verze není známé.

**Volant a návrat hudby** · Čeká na test

V zaparkovaném autě vyzkoušej ovládání z volantu a návrat po odpojení během přehrávání i po ruční pauze. Google DHU umožňuje část zkoušek na PC. [Test Android Auto na PC](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-DHU-Windows.zip)

**Přehled vývoje a návod do auta** · Hotovo

Na webu najdeš plán dalších verzí, historii změn, aktuální úkoly a postup pro připojení k Octavii.

**Hudba po odpojení** · Hotovo

Otevření ChatGPT z Cockpitu zruší čekající obnovení přehrávání. V simulaci se zvukový výstup Bluetooth připojil o tři sekundy později. Přehrávač pokračoval na uloženém místě. Po ručním spuštění a pauze nebo dalším odpojení zůstal zticha.

Verze 0.16.0 prošla 118 místními testy a instalací na emulátorech Androidu 8, 13 a 15.

## Historie verzí

<details open><summary><b>0.16.0 · Cockpit ONO pro Android Auto</b>  —  16. 12. 2026</summary>

- V nabídce aplikací Android Auto hledej Cockpit ONO. Vyber stanici a klepni na Navigovat. Palivo a oblíbené stanice nastav předem na telefonu.
- Bez polohy se stanice řadí abecedně. Uložené ceny jsou označené. Android Auto může službu z APK mimo Google Play skrýt. Zobrazení ONO v DHU a autě čeká na ověření.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.16.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.16.0.zip)

</details>

<details><summary><b>0.15.0 · Cena tankování, audioknihy a karty</b>  —  16. 12. 2026</summary>

- V TANK ONO načti ceny a zadej počet litrů. Při ceně 35 Kč/l například za 40 litrů zaplatíš přibližně 1 400 Kč.
- Ve frontě označ nahrávku jako audioknihu. Přehrávač si zapamatuje pozici a nabídne návrat o 15 sekund. V Nastavení → Další → Karty panelu upravíš pořadí a viditelnost karet telefonu. Android Auto dál zobrazuje hudební katalog.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.15.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.15.0.zip)

</details>

<details><summary><b>0.14.0 · Příprava na cestu a instalace</b>  —  16. 12. 2026</summary>

- V Nastavení → Další otevři Před připojením nebo Záloha předvoleb. Ověříš hudbu a přehrávač nebo přeneseš nastavení bez adres.
- Průvodce pro Windows pomůže s párováním přes Wi-Fi i kontrolou USB. Před instalací ověří soubory a nechá tě potvrdit model zařízení.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.14.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.14.0.zip)

</details>

<details><summary><b>0.13.0 · Profily řidičů a automatická noc</b>  —  16. 12. 2026</summary>

- V Nastavení → Další si vyber profil řidiče a čas pro ztlumení panelu telefonu. Každý profil si pamatuje jazyk, vzhled a hudební předvolby.
- Hudba, playlisty a cesty zůstávají společné. Android Auto zobrazuje hudební katalog. Jeho rozhraní můžeš vyzkoušet na PC přes Wi-Fi nebo USB.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.13.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.13.0.zip)

</details>

<details><summary><b>0.12.0 · Hudba a fronta</b>  —  16. 12. 2026</summary>

- Naposledy hraná alba a playlisty najdeš v katalogu na telefonu i v Android Auto. Při parkování otevři frontu, přesuň další skladby nebo ulož pořadí jako nový playlist.
- V Nastavení můžeš zapnout ReplayGain. U skladeb s podporovanou značkou ztlumí hlasitější nahrávky. Hlasitost telefonu zůstane stejná.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.12.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.12.0.zip)

</details>

<details><summary><b>0.11.0 · Hlas a přehled před cestou</b>  —  16. 12. 2026</summary>

- V Cestách si nech přečíst počasí v cíli a cenu paliva TANK ONO ve zvoleném pořadí. Po návratu z ChatGPT najdeš pokračování v hudbě nad zkratkami.
- V Nastavení → Další → Hlasové povely si vytvoř vlastní fráze. Volba Pouze v zařízení vyžaduje Android 12+, přístup k mikrofonu a podporovaný místní jazykový model.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.11.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.11.0.zip)

</details>

<details><summary><b>0.10.0 · Cesty a parkování</b>  —  16. 12. 2026</summary>

- Připrav si cestu s cílem, playlistem a čerpací stanicí. Ulož si po zaparkování polohu auta pro pěší návrat.
- Při odjezdu můžeš porovnat počasí ve městech na trase podle časů příjezdu a zobrazit výstrahy MeteoAlarm pro Česko a Slovensko.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.10.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.10.0.zip)

</details>

<details><summary><b>0.9.0 · Moje palivo a oblíbené stanice</b>  —  16. 12. 2026</summary>

- TANK ONO si pamatuje palivo i oblíbené stanice. Společnou cenu uvidíš jednou, výjimky přímo u poboček.
- V Nastavení → Další → Navigace vybereš Google Maps, Waze nebo Mapy.com pro cestu domů i k čerpací stanici.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.9.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.9.0.zip)

</details>

<details><summary><b>0.8.4 · Aktualizace přímo v Cockpitu</b>  —  16. 12. 2026</summary>

- V Nastavení otevři Aktualizace. Uvidíš novinky a po zaparkování můžeš stáhnout další verzi.
- Cockpit ověří SHA-256, podpis, balíček a verzi. Instalaci potvrdíš v Androidu. V režimu Jízda a během projekce Android Auto je aktualizace nedostupná.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.8.4.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.8.4.zip)

</details>

<details><summary><b>0.8.3 · Návrat k hudbě bez překvapení</b>  —  15. 12. 2026</summary>

- Otevření ChatGPT z Cockpitu zruší automatické spuštění hudby po opětovném připojení auta.
- Při pauze se zastaví časovače pro ukládání pozice a posuvník.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.8.3.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.8.3.zip)

</details>

<details><summary><b>0.8.2 · Přístup k hudební knihovně</b>  —  15. 12. 2026</summary>

- Systémový přehrávač už může načíst alba a skladby. Cockpit kontroluje oprávnění až ve chvíli, kdy zná připojenou aplikaci.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.8.2.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.8.2.zip)

</details>

<details><summary><b>0.8.1 · Správná skladba na panelu</b>  —  15. 12. 2026</summary>

- Panel čte stav přímo z přehrávače. Po návratu do aplikace odpovídá název i srdce právě přehrávané skladbě.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.8.1.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.8.1.zip)

</details>

<details><summary><b>0.8.0 · Nový panel a režim Jízda</b>  —  15. 12. 2026</summary>

- Při projekci Android Auto se panel zjednoduší. Zůstanou velká tlačítka, hodiny a stručné počasí.
- V přehledu přibyly oblíbené skladby na jedno klepnutí, fronta a rozbalovací předpověď.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.8.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.8.0.zip)

</details>

<details><summary><b>0.7.0 · Podpora tabletů a Androidu 8+</b>  —  15. 12. 2026</summary>

- Poloha je volitelná. Posuvníkem se dá přejít na jiné místo ve skladbě.
- Přehrávač si pamatuje náhodné přehrávání i opakování a po připojení auta počká na zvolený zvukový výstup.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.7.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.7.0.zip)

</details>

<details><summary><b>0.6.0 · Ceny podle stanice TANK ONO</b>  —  15. 12. 2026</summary>

- U každé pobočky jsou vlastní ceny a datum platnosti. Stanice a ceník se načítají nezávisle.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.6.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.6.0.zip)

</details>

<details><summary><b>0.5.0 · Ceník paliv</b>  —  14. 12. 2026</summary>

- Karta TANK ONO ukazuje ceny v Kč za litr. Při výpadku sítě označí uložené údaje staré nejvýše 24 hodin.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.5.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.5.0.zip)

</details>

<details><summary><b>0.4.0 · Vyhledávání stanic TANK ONO</b>  —  14. 12. 2026</summary>

- Cockpit spočítá vzdálenost ke stanicím a předá vybranou pobočku do map. Přibyly české i slovenské hlasové povely.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.4.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.4.0.zip)

</details>

<details><summary><b>0.3.0 · Pořadí a záloha playlistů</b>  —  14. 12. 2026</summary>

- Skladby lze seřadit ručně. Záloha playlistů se při obnově sloučí s místními seznamy.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.3.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.3.0.zip)

</details>

<details><summary><b>0.2.0 · Vlastní playlisty a čeština</b>  —  14. 12. 2026</summary>

- Přibyly vlastní složky, výběr alba z auta, přepínání češtiny a slovenštiny i čtení předpovědi.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.2.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.2.0.zip)

</details>

<details><summary><b>0.1.0 · První verze Cockpitu</b>  —  14. 12. 2026</summary>

- Lokální hudba s uloženou pozicí, mobilní panel, mediální služba pro Android Auto, počasí a otevření oficiální aplikace ChatGPT.

[APK](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-0.1.0.apk) · [Zdrojový kód](https://github.com/Adamcool25/SkodaOctaviaOps/raw/refs/heads/builds/Cockpit-source-0.1.0.zip)

</details>

[Poslední změny na GitHubu](https://github.com/Adamcool25/SkodaOctaviaOps/commits/main/)
