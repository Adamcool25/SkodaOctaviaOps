# ONO v autě 0.19.0
1. V telefóne otvoriť ONO v autě (nová žltá ikona), skontrolovať cenu, porovnanie s priemerom ČR, denný a nočný vzhľad. Nastaviť palivo, objem nádrže a prípadne „Pumpa musí mať“.
2. V DHU (Android Auto → Nastavenia pre vývojárov → Spustiť server hlavnej jednotky) overiť názov a ikonu v spúšťači, farbu značiek, „ČR −x,xx“ v nadpise, zachádzku pri príkaze `speed` a `location`, filter, detail s úsporou a tlačidlo Natankované.
3. V režime lietadlo otvoriť aplikáciu v telefóne aj v aute: bez pádu, s cenníkom a časom „uložená cena z …“.
4. V Octavii pri parkovaní zopakovať klepnutie na pumpu a Natankované.
# Cockpit ONO 0.18.0
1. Na telefóne otvoriť Cockpit ONO, povoliť presnú polohu a údaje o palive auta, ak ich Android ponúkne. Zvoliť palivo a obľúbené stanice.
2. V Android Auto → Nastavenia pre vývojárov spustiť server hlavnej jednotky. Na PC `adb forward tcp:<port> tcp:5277` a DHU s konfiguráciou s `[sensors] fuel = true` a `[general] fueltypes`. Overiť mapu s polohou a značkami, poradie, obnovenie potiahnutím, tlačidlá Palivo, Obľúbené a Všetky, detail a jedno klepnutie na Navigovať. Príkazmi DHU `location`, `speed`, `fuel`, `range` a `lowfuel` overiť stanice za vami, dojazd a Málo paliva. Zaznamenať, ktorá navigácia prijala cieľ a či vyžadovala potvrdenie.
3. V Octavii pri parkovaní zopakovať klepnutie na stanicu a zistiť, či auto posiela palivo a dojazd. Za jazdy obsluhuje vodič iba podľa pravidiel, test zoznamu počas pohybu robí spolujazdec.

# Akceptačný test pri parkovaní
1. Zálohovať podpisový kľúč a heslo oddelene. Na S24 Ultra zaznamenať verziu Androidu, One UI, Auto a ChatGPT. Nainštalovať APK podľa README. Odmietnuť a potom povoliť hudbu. Otestovať MP3, AAC a FLAC, obal, vyhľadanie a oba playlisty.
2. Zamknúť telefón počas prehrávania. Skúsiť systémové pauza, ďalej, späť, hovor a navigačný pokyn. Porovnať uloženú pozíciu po zatvorení, výpadku služby a systémovom Play. Porovnať spotrebu počas hodiny a v pokoji.
3. Bez internetu overiť lokálnu hudbu a chybový stav počasia. S internetom overiť mesto aj zamietnutie polohy. Skúsiť obe reči, chýbajúci ChatGPT a potom otvorenie, Voice, smerovanie zvuku a ručný návrat.
4. DHU na počítači s Android SDK a pripojeným telefónom. Po zapnutí servera hlavnej jednotky na telefóne použiť adb forward tcp:5277 tcp:5277 a desktop-head-unit. Overiť ikonu, katalóg, hlasový výber, ovládanie a zmenu mapy bez straty relácie.
5. V Octavii zopakovať pri kábli aj bezdrôtovo podľa výbavy. Overiť hlasitosť a skladby na volante, mikrofón, odpojenie počas hry aj pauzy a návrat s aktívnou aj ukončenou službou. Zaznamenať zvlášť otvorenie aplikácie, spojenie služby a štart zvuku.
6. Pred vydaním vyššej verzie cez rovnaký podpis overiť zachovanie nastavení a playlistov. Zapísať výsledok každého bodu do TEST_RESULTS.

Pre 0.2.0 otestovať na telefóne inštaláciu cez 0.1.0, jazyk systému a vlastnú voľbu jazyka, USB strom po reštarte, zmazanie playlistu bez zmazania súborov a lokálny hlas po otázke na počasie. Porovnať pri odpojení poradie udalostí NOISY, DISCONNECT a PAUSE. Ďalší vývoj bez auta môže doplniť zálohy playlistov, ručné poradie a meranie času prehľadávania veľkých knižníc.

Pre verziu 0.3.0 vytvoriť playlist, presunúť poslednú skladbu na začiatok a po výbere v aute overiť poradie. Zálohovať, odpojiť USB, pridať ďalšiu skladbu a obnoviť. Overiť, že sa miestna skladba zachovala a odpojené položky po opätovnom pripojení fungujú. Pred testom v aute skontrolovať funkčnosť hlasov a povolení na telefóne. Automatizovaný test inštalácie je v scripts/emulator-smoke.sh.

Pre 0.4.0 použiť iba schválený distribučný kanál na spravovanom zariadení. Overiť načítanie oficiálneho cenníka a dátum platnosti, porovnať aktuálne ceny v konkrétnej pobočke, vyskúšať vyhľadávanie s polohou aj bez nej a odovzdanie súradníc do máp. Ak sa zmenila URL cenníka, aktualizovať FuelActivity.PRICES až po potvrdení zdroja.

Pre verziu 0.6.0 skontrolovať na telefóne ceny dvoch pobočiek oproti originálu, výber stanice, označenú zálohu bez siete a otvorenie trasy do najbližšej pumpy. Porovnať po povolení aj zamietnutí polohy.

0.8.3 na súkromnom tablete vyskúšať podpísané APK z builds. Ak sa opäť objaví všeobecné hlásenie, zistiť konkrétny kód podľa README. Nemažte pôvodnú inštaláciu. Overiť aj posuvník, návrat k hudbe po ChatGPT, uložené režimy a oneskorené pripojenie zvoleného výstupu v aute.

Pre Windows najprv vyhodnotiť krátky kód zo skriptu Cockpit-USB.cmd. Pri USB_CHYBA preveriť kábel, ovládač a potvrdenie na tablete. Pred prípadnými ďalšími zmenami overiť, či vznikla chyba inštalácie APK alebo iba pripojenia. Nežiadať IMEI ani výpis všetkých zariadení.

Pri parkovaní overiť 0.8.3 s reálnym obalom a dlhou skladbou v češtine aj slovenčine. Skontrolovať pridanie do obľúbených, výber ďalšej skladby z poradia, predpoveď, zväčšené písmo a otočenie. Pred pripojením Android Auto skúsiť obe ručné voľby režimu. Overiť vynútenú Jazdu po pripojení aj obnovenie voľby po odpojení. Skontrolovať aj prípad s otvorenou ponukou.

Po overení obľúbených na emulátore je ďalším krokom porovnanie s reálnym zariadením. Pri chybe inštalácie 0.8.3 na T20S stačí krátky kód zo skriptu, bez logov alebo snímok identifikátorov. Pre fyzický test hudby zaznamenať, či po prepnutí skladby na volante zodpovedá názov a stav srdca na paneli prehrávanej skladbe.

Pre DHU vo Windows možno použiť aj priame USB podľa scripts/dhu/CTI-ME.txt. Zaznamenať oddelene, či sa otvorí Android Auto, či je viditeľný Cockpit, či sa načítajú albumy, funguje výber a či zostane prehrávanie aktívne po prepnutí na mapu. Pri chýbajúcej ikone najprv skontrolovať ponuku hostiteľa. Nezamieňať s chybou inštalácie APK.

Pre 0.8.3 v zaparkovanom aute zapnúť pokračovanie aj pauzu po odpojení. Odpojiť počas hudby a overiť návrat bez ručnej pauzy. Zopakovať po ručnej pauze a overiť ticho. Potom odpojiť počas hudby, z Cockpitu otvoriť ChatGPT a znovu pripojiť. Rozlíšiť automatiku Cockpitu a samostatný príkaz Play od hostiteľa. Po rozhovore vyskúšať ručné pokračovanie. Pri tomto teste nepoužívať telefón počas jazdy.

Ak telefón nepovoľuje inštaláciu, zistiť presné hlásenie. Na spravovanom zariadení postupovať so správcom podľa IT_REVIEW.md. Druhý kompatibilný telefón musí sám prevádzkovať Android Auto aj Cockpit. Web ani DHU neprenesú aplikáciu do auta bez telefónu.

Overiť Cockpit-S24.cmd na fyzickom Galaxy S24 Ultra a v 0.8.5 zjednotiť diagnostiku Windows. Zachovať samostatnú kontrolu modelu T20S a nevypisovať identifikátory zariadení.

Prechod 0.8.3 alebo 0.8.4 → 0.9.0 na Galaxy S24 Ultra vykonať bez odinštalovania. Skontrolovať playlisty, obľúbené a jazyk, pri parkovaní otvoriť Nastavenia → Aktualizácie. Z 0.8.4 otestovať stiahnutie v aplikácii, zamietnutie, zrušenie a potvrdenie v Androide aj prerušenie projekciou.

Pred implementáciou návrhov načítať príslušné rozhodnutia podľa AGENTS.md. Ďalšie čísla verzií sú orientačné.

Pri parkovaní v 0.9.0 vyskúšať obľúbené stanice, zmenu paliva, skrytie cien, cenu zhodnú s webom a tri mapové aplikácie. Ďalšie schválené úlohy sú v PROGRESS.md.

0.10.0 otestovať na zaparkovanom S24 Ultra. Zamietnuť polohu, vyskúšať približnú aj presnú a skontrolovať presnosť pred uložením. Preskúšať zrušenie náhrady, smer pešo a zmazanie. Overiť predpoveď s dvoma zastávkami aj zlyhanie siete a osobitne prechod do projekcie pri otvorenom dialógu.

## Skúška hlasu 0.11.0
Pri parkovaní overiť na S24 Ultra hlasové modely češtiny aj slovenčiny. V režime Iba v zariadení zamietnuť mikrofón, potom povoliť a v režime lietadlo skúsiť pauzu, pokračovanie a vlastnú skratku. Overiť zrušenie posluchu a čítania pri odchode z panelu. Porovnať prehľad s cenníkom a hodinou príjazdu. Overiť návrat z ChatGPT s ručným obnovením skladby aj po ukončení služby.

## Hudba 0.12.0
Overiť posledné albumy a playlisty na S24 Ultra a v katalógu Android Auto. Pri parkovaní presunúť tretiu skladbu na druhú pozíciu, uložiť playlist a overiť poradie po reštarte. Porovnať pri nízkej hlasitosti rovnakú nahrávku bez značky a so značkou −6 dB, vypnúť ReplayGain a skontrolovať úroveň po hovore.

## Skúška 0.13.0
V nastaveniach pri parkovaní vytvoriť druhý profil, zmeniť jazyk a náhodné prehrávanie, vrátiť pôvodný profil a porovnať nastavenia. Skúsiť začiatok a koniec noci cez aktuálnu minútu. Podľa scripts/dhu/CTI-ME.txt vyskúšať W so spárovaným počítačom. Zobrazenie hudobného katalógu v Octavii už doložené, ostáva overiť zvuk, ovládanie a obnovu prehrávania. Nezverejňovať osobné snímky.

## Skúška 0.14.0
Vyskúšať priebeh W a A na spárovanom S24 Ultra, pri možnosti aj U bez inštalácie. Po skúške vypnúť ladenie. V novom profile obnoviť vlastnú zálohu nastavení a overiť jazyk, noc a hlas. Skontrolovať Pred pripojením pred a po návšteve SmartLinku. Zaznamenať iba výsledok, bez adries a identifikátorov.

## Najbližší test 0.15.0
Na S24 Ultra aktualizovať cez Cockpit-Connect.cmd (W, A pre spárovaný PC), po teste vypnúť ladenie. Skontrolovať vlastný profil a playlisty. Vyskúšať pri parkovaní výpočet pre 40 litrov, prepnutie dvoch označených nahrávok, návrat o 15 s a zmenu poradia kariet. Počas projekcie sa má zachovať jednoduchý režim Jazda.
Katalóg a hudba v aute už boli potvrdené na skoršej verzii. Majiteľ zatiaľ neskúšal volant ani nové pripojenie. V zaparkovanej Octavii otestovať ďalšiu a predchádzajúcu skladbu, hlasitosť a pripojenie po odpojení pri hraní aj po ručnej pauze. Zapísať verziu, typ pripojenia a výsledky bez identifikátorov. Doplniť meranie spotreby, prerušenia a hlas podľa úvodného zoznamu.

0.16.0 v DHU overiť samostatnú položku Cockpit ONO, poradie staníc s polohou a bez nej, obľúbené, cenu, Navigovať a návrat k hudbe. V zaparkovanej Octavii zopakovať cez SmartLink vrátane volantu a odpojenia.
