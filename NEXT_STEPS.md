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

Pre verziu 0.5.0 porovnať tabuľku s oficiálnym HTML dokumentom TANK ONO, skontrolovať produkty, čas platnosti a použité jednotky. Pre overenie stačí aj uložené verejné HTML bez cookies. Na zariadení preveriť výsledok vyhľadávania staníc a zobrazenie označenej zálohy bez internetu.
