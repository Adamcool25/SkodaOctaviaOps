# Škoda AI Cockpit · 0.3.0
Osobná skúšobná verzia pre Android 10 a novší, cieľové API 35. Zariadenie Samsung Galaxy S24 Ultra a Octavia IV zatiaľ čakajú na test. Bez rootu, úprav auta a OpenAI API. Neoficiálny projekt.

## Inštalácia
1. V zaparkovanom aute alebo doma stiahnite podpísaný súbor Cockpit-0.3.0.apk do telefónu. Otvorte ho cez Moje súbory. Ak Android požiada, povoľte inštaláciu z tohto zdroja len na čas inštalácie. Ak bezpečnostná politika inštaláciu zakáže, použite schválený distribučný kanál.
2. Otvorte aplikáciu a povoľte prístup k hudbe. Do Music skopírujte aspoň dve lokálne nahrávky. Stiahnuté skladby chránené Spotify nie sú samostatné hudobné súbory. V knižnici vyberte album, interpreta, priečinok alebo skladbu. MP3, AAC a FLAC závisia aj od kodeku. Obal sa zobrazí pri dostupnej miniatúre.
3. Počas prehrávania pridajte skladbu do Obľúbených alebo Môjho mixu. Nastavenia → Ďalšie umožňujú zvoliť playlist pri prvom stlačení ▶ v prázdnom prehrávači, vzhľad, adresu domova a zdieľať diagnostický súhrn.
4. Pripojte telefón k Android Auto. Medzi médiami hľadajte Škoda AI Cockpit. Ak chýba, skontrolujte prispôsobenie spúšťača. Android Auto môže APK mimo Play skryť. Pre vývojársky test médií podľa dostupnosti otvorte nastavenia Android Auto, opakovane klepnite na verziu, potvrďte vývojársky režim a v jeho ponuke skontrolujte Neznáme zdroje. Povoľujte iba na kontrolovaný test dôveryhodného APK. Táto voľba je oddelená od inštalácie v telefóne. Bezpečnostné obmedzenia jazdy ponechajte aktívne.
5. Pre obnovenie zvoľte v aute Cockpit ako posledný prehrávač. V aplikácii zapnite pokračovanie a ponechajte pauzu po odpojení. Otestujte odpojenie počas hudby aj po ručnej pauze. Ak Android službu ukončil, skúste systémové Play. Pri nečakanom prehrávaní skontrolujte aj samostatnú automatiku Android Auto.
6. Funkcie telefónu používajte pri parkovaní. Hovoriť s ChatGPT otvorí nainštalovanú aplikáciu a pozastaví vlastnú hudbu. Prihláste sa priamo v ChatGPT, klepnite na hlas, ukončite rozhovor a po návrate stlačte ▶. Cockpit nezískava údaje účtu. Vlastné hlasové príkazy spúšťa samostatné tlačidlo. Skúste „Ďalšia skladba“, „Pusti Whitney Houston“, „Aké je počasie?“ alebo „Spusti navigáciu domov“. Rozpoznávanie preferuje offline režim, poskytovateľ môže použiť internet.
7. Pre predpoveď zadajte mesto, prázdna hodnota zruší aktualizácie. Aktualizuje sa po otvorení a každých 30 minút pri zobrazení. Moja poloha jednorazovo použije približnú sieťovú polohu na Android 11+. Mesto alebo súradnice dostáva [Open-Meteo](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). Domáca adresa sa pri navigácii odovzdá mapovej aplikácii.

## Aktualizácie
Inštalujte podpísané APK s rovnakým balíkom sk.cockpit, tým istým kľúčom a vyšším versionCode priamo cez starú verziu. Neodinštalujte ju a nemažte dáta. Playlisty používajú identifikátory MediaStore, ktoré sa po presune súborov môžu zmeniť. Pri konflikte podpisu zastavte inštaláciu. Záloha kľúča je nevyhnutná, v Git nie je.

## Vývoj a distribúcia
JDK 21, Gradle 8.11.1, Android SDK Platform 35, Build Tools 35.0.0. Nastavte ANDROID_HOME a spustite `gradle testDebugUnitTest lintDebug assembleRelease`. Výstup v build/outputs/apk/release pred podpisom nie je inštalovateľný. Workflow v .github/workflows/android.yml overí testy a vytvorí artefakty. Na main podpisuje v oddelenom prostredí GitHub Actions signing. Nastavte ochranu prostredia pre main a tajomstvá COCKPIT_P12_BASE64 (Base64 súboru cockpit.p12 bez zalomení) a COCKPIT_PASSWORD (heslo). Neukladajte ich do Git ani chatu. Potom stiahnite artefakt Cockpit a rozbaľte APK. Workflow ešte nebežal na GitHub.

[Skutočné vykreslenie na výšku](docs/phone.png) · [Na šírku](docs/landscape.png) · [Vizuálny koncept oboch obrazoviek](concept.png) · [Limity](KNOWN_ISSUES.md) · [Testy](TEST_RESULTS.md)

## Funkcie od 0.2.0
Na telefóne otvorte **Nastavenia → Ďalšie**. V češtine použite **Nastavení → Další**.

- Jazyk aplikácie ponúka slovenčinu, češtinu a systémový jazyk (pre ostatné jazyky slovenčina). Češtinu hlasových povelov zapnite nezávisle v prvom dialógu nastavení.
- V časti Priečinky a USB pridajte lokálny priečinok cez systémový výber. Potvrďte čítanie. Aplikácia prehľadá aj podpriečinky. Pri opätovnom zapojení média použite Obnoviť. Odobratie prístupu súbory nezmaže. Pre hudbu už viditeľnú v systémovej knižnici tento krok vynechajte, inak sa môže zobraziť dvakrát.
- V časti Správa playlistov vytvorte alebo odstráňte zoznam. Pri prehrávanej skladbe zvoľte Upraviť playlisty a označte zoznamy. Po vytvorení nového zoznamu ho pre aktuálnu skladbu zaškrtnite. V aute otvorte Playlisty. Staršie zoznamy začínajú v poradí knižnice. Nové skladby sa pripájajú na koniec.
- Pri aktívnom spojení ponuka Preferované vozidlo zobrazí dostupné Bluetooth a USB audio výstupy. Výber obmedzí vlastné automatické pokračovanie hudby na situáciu, keď je daný názov dostupný. Ak telefón auto neukazuje, ponechajte všetky vozidlá. Funkcia neblokuje systémové Play.
- V prvom dialógu nastavení zapnite čítanie počasia. Zadajte mesto a po stlačení tlačidla hlasového príkazu sa spýtajte na počasie. Odpoveď používa lokálny hlas jazyka aplikácie. Ak chýba, v nastaveniach syntézy reči telefónu doinštalujte hlas. Pravidelná aktualizácia ostáva tichá.
- Export diagnostiky otvorí systémové zdieľanie. Pred odoslaním skontrolujte obsah. Posledných 50 udalostí obsahuje čas UTC a druh udalosti, bez adries, skladieb, príkazov a polohy.

## Zmena poradia a zálohovanie od verzie 0.3.0
V **Nastavenia → Ďalšie → Správa playlistov → Poradie skladieb** vyberte playlist, skladbu a jej novú pozíciu. Odpojené položky zostávajú v poradí ako nedostupné. Prehrávač použije nové poradie pri ďalšom otvorení playlistu a výbere skladby. Vypnite náhodný režim, ak chcete prehrávať presne v nastavenom poradí.

Pred aktualizáciou od 0.3.0 je možné vybrať **Zálohovať playlisty**. Uložte súbor Cockpit.playlists na súkromné miesto. Obsahuje názvy zoznamov a URI, ktoré môžu prezradiť názvy priečinkov a súborov. Nie je šifrovaný. Hudbu, adresu domova, nastavenia a prístupové oprávnenia neobsahuje. Bežná aktualizácia s rovnakým podpisom zálohu nevyžaduje.

**Obnoviť playlisty** načíta súbor a po potvrdení zlúči zoznamy. Pri rovnakom názve ponechá miestne poradie a na koniec pridá chýbajúce skladby zo zálohy. Zoznamy s odlišným názvom vytvorí. Na novom zariadení nemusia identifikátory skladieb súhlasiť. Po reinštalácii znova povoľte hudbu a vyberte rovnaké priečinky. Načítanie zálohy samo neudeľuje žiadne oprávnenia na čítanie hudby. Formát má limity 8 MiB, 1000 zoznamov a 100 000 položiek celkom.

## Kontrola na emulátore
Pre vývojárov je pripravený skript `scripts/emulator-smoke.sh`. Vyžaduje čistý testovací AVD Android 15 (API 35), adb, ffmpeg a Bash. Spúšťajte až po dokončení štartu. Vytvorí dve skúšobné MP3, udelí prístup k hudbe v AVD a ponechá testovacie dáta v emulátore. Uveďte skutočný identifikátor testovacieho emulátora. Druhé APK je voliteľná staršia verzia na kontrolu aktualizácie.

```sh
ANDROID_SERIAL=emulator-5554 scripts/emulator-smoke.sh /workspace/Cockpit-0.3.0.apk /workspace/Cockpit-0.2.0.apk
```
