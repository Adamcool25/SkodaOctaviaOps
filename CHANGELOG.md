# 0.25.0
Keď ONO naviguje k pumpe pri zdieľanej trase, v aute je navrchu „Pokračovať do cieľa“; zastávky trasy sa navigácii odovzdať nedajú. Pumpy na trase ukazujú, ako ďaleko je ďalšie ONO, alebo že je posledné. Ceny sa po výpadku signálu a počas dlhej jazdy skúšajú stiahnuť znova. Po zastavení si zoznam 3 minúty pamätá smer jazdy. Overené testami, v DHU ani v aute zatiaľ nie.

# 0.24.0
Na mapách Mapy.com v aute je v ľavom dolnom rohu ich oficiálne logo, ako to žiadajú podmienky; autorské práva ostávajú textom vpravo dole.

# 0.23.0
V ozubenom koliesku v aute pribudol výber podkladovej mapy ONO: Google (mapa Android Auto), Mapy.com základná, turistická a letecká, OpenStreetMap. Mapy.com používajú vlastný kľúč vodiča a dlaždice sa podľa podmienok neukladajú do telefónu. Namiesto loga Mapy.com je zatiaľ len text.

# 0.22.0
Príprava na interný test v Google Play, lebo auto neukáže Car App Library aplikáciu nainštalovanú mimo dôveryhodného zdroja: cieľ Android 16 a nové meno balíka `sk.cockpit.pumpy` (inštaluje sa ako samostatná aplikácia, kľúč Mapy.com treba zadať znova). Testy a lint prešli; v telefóne, DHU ani aute táto verzia ešte neoverená.

# 0.21.1
V detaile pumpy na trase z Mapy.com je pri kilometroch „Vzdialenosť po trase“ namiesto „vzdušnou čiarou“.

# 0.21.0
Z Mapy.com sa dá cez Zdieľať poslať cieľ do „ONO v autě“. Auto potom ukáže TANK ONO po trase s kilometrami po ceste. Treba vlastný bezplatný kľúč Mapy.com, vkladá sa v telefóne a ostáva len v ňom. Bez kľúča, internetu alebo pumpy na trase ostáva doterajší zoznam. S odkazmi z aplikácie Mapy.com v telefóne a so živým kľúčom ešte neoverené.

# 0.20.0
V Android Auto je ozubené kolečko s nastavením: palivo, objem nádrže, co musí pumpa mít, navigace po otevření, jazyk, statistika a vrácení posledního tankování. Kratší nadpis s cenou, nižší první řádek seznamu a opravený úvodní text.

# 0.19.2
Jasnejší text úspory v detaile pumpy („na 45 l ušetříte 58 Kč“, pri drahšej pumpe „připlatíte“). Palivo a objem nádrže sú spolu v časti „Moje auto“ v telefóne.

# 0.19.1
Klepnutie na pumpu v zozname v Android Auto (najbližšie, obľúbené aj všetky) už nespúšťa navigáciu hneď. Najprv sa otvorí detail s cenou, porovnaním s priemerom ČR, vzdialenosťou, zachádzkou a veľkým tlačidlom Navigovať, ktoré odovzdá pumpu navigácii vybranej Android Auto (napr. Mapy.com). V telefóne je krátke vysvetlenie, ako zvoliť Mapy.com.

# 0.19.0
Aplikácia ONO sa volá „ONO v autě“ (telefón aj Android Auto) a má novú ikonu: červený textový znak ONO na žltej. Telefón používa farby TANK ONO (žltá, tmavočervená, biela, grafit), veľkú kondenzovanú cenu a čitateľný nočný režim podľa systému. Na mape v aute sú značky púmp v červenej (cez deň) a žltej (v noci). V telefóne vyberiete, čo musí pumpa mať (nafta, Natural 95, 98, LPG, AdBlue, CNG, umyváreň) a auto ukáže len tie pumpy. Posledný cenník ostáva v telefóne bez časového limitu, pri starších cenách sa ukáže čas načítania. Cena sa porovná s týždenným priemerom ČR od ČSÚ, detail pumpy ukáže úsporu na plnú nádrž a tlačidlo Natankované sčíta úsporu za mesiac a rok. Za jazdy pumpy ukazujú odhad zachádzky v minútach podľa smeru jazdy. Voliteľná štatistika navigácií je len v telefóne s exportom do súboru. Balík sk.cockpit.ono a podpis ostali, aktualizácia nevyžaduje preinštalovanie. Hudobná aplikácia sa nemení.
# 0.18.0
Cockpit ONO je prerobený pre vodiča. Prvá obrazovka v Android Auto ukazuje mapu hostiteľa s vašou polohou, značkami staníc a najlepšou stanicou navrchu. Jedno klepnutie na stanicu spustí navigáciu v navigačnej aplikácii Android Auto. Poloha sa sleduje priebežne, pri jazde majú prednosť stanice pred vami a zoznam sa počas jazdy zbytočne nepreskladá. Ak auto posiela údaje o palive, v nadpise je dojazd alebo upozornenie Málo paliva, stanice mimo dojazdu idú na koniec a palivo sa môže zvoliť podľa auta. V aute pribudli tlačidlá na zmenu paliva, obľúbené stanice a zoznam A–Z s detailom. Voliteľná automatická navigácia na najlepšiu stanicu sa zapína v telefóne. Aplikácia ONO má vlastnú obrazovku nastavení v telefóne a používa Car App Library 1.8.0. Hudobná aplikácia sa funkčne nemení.

# 0.17.1
V katalógu Android Auto sú hneď za Skladbami Obľúbené. Cockpit ONO ukazuje na prvej obrazovke obľúbené stanice a pod nimi najbližšie, bez ďalšieho klepnutia. Skladby bez značky interpreta alebo albumu už nezobrazujú „<unknown>“. Hlasový príkaz s názvom albumu alebo interpreta prehrá celý album alebo interpreta, príkaz bez názvu pokračuje v poslednej skladbe.

# 0.17.0
Cockpit ONO je samostatná aplikácia vedľa hudby. Verzia 0.16.0 mala službu ONO v hudobnom balíku a Android Auto preto skrylo hudobnú položku Škoda AI Cockpit. Teraz Android Auto zobrazí obe položky a karta hudby vedľa mapy opäť funguje. Telefón dostane druhú ikonu Cockpit ONO na výber paliva, obľúbených staníc a povolenie polohy. Verzia je podpísaná novým kľúčom, preto pred inštaláciou odinštalujte starší Cockpit.

# 0.16.0
Cockpit ONO je samostatná služba pre body záujmu v Android Auto. Používa vybrané palivo a obľúbené stanice z telefónu. Zobrazí spoločnú cenu, výnimky a vzdialenosť vzdušnou čiarou. Bez polohy zoradí stanice podľa názvu. Detail odovzdá súradnice navigácii. Dostupnosť služby závisí od hostiteľa a zdroja inštalácie.

# 0.15.0
V TANK ONO po načítaní cien zadajte počet litrov a uvidíte odhad celkovej sumy. Vo fronte označte nahrávku ako audioknihu pre zapamätanie pozície a návrat o 15 sekúnd. V Nastaveniach → Ďalšie → Karty panela zmeňte poradie a viditeľnosť kariet telefónu.

# 0.14.0
V Nastaveniach → Ďalšie skontrolujte pred pripojením hudbu a prehrávač alebo preneste predvoľby bez adries. Sprievodca pre Windows podporuje párovanie a inštaláciu cez Wi-Fi aj kontrolu pripojenia USB.

# 0.13.0
V nastaveniach telefónu si zvoľte profil vodiča a čas automatického nočného režimu. Každý profil si pamätá jazyk, vzhľad a hudobné predvoľby. V Android Auto ostáva hudobný katalóg. Na PC ho môžete vyskúšať cez Google DHU s Wi-Fi alebo USB.

# 0.12.0
V katalógu telefónu aj Android Auto nájdete naposledy hrané albumy a playlisty. Pri parkovaní môžete presunúť nasledujúce skladby a uložiť front ako playlist. Voliteľný ReplayGain stíši hlasnejšie skladby so značkou REPLAYGAIN_TRACK_GAIN.

# 0.11.0
Pred cestou si vypočujte počasie v cieli a cenu paliva TANK ONO vo zvolenom poradí. Nastavte si vlastné hlasové skratky a na podporovanom Androide 12+ aj rozpoznávanie iba v zariadení. Po návrate z ChatGPT je ručné pokračovanie v hudbe nad skratkami.

# 0.10.0
Cesty a parkovanie uložia na požiadanie miesto auta aj pripravenú cestu s cieľom, playlistom a čerpacou stanicou. Pri odchode môžete porovnať predpoveď pre mestá na trase a zobraziť výstrahy MeteoAlarm pre Česko a Slovensko.

# 0.9.0
TANK ONO si pamätá palivo aj obľúbené stanice. Spoločná cena sa zobrazuje raz, výnimky pri pobočkách. V ďalších nastaveniach si vyberte Google Maps, Waze alebo Mapy.com pre cestu domov a k stanici.

# 0.8.4
V nastaveniach pribudla kontrola aktualizácií s prehľadom zmien. Cockpit pred odovzdaním APK Androidu overí SHA-256, podpis, balíček aj verziu. Počas projekcie Android Auto a v režime Jazda sa aktualizácia nedá spustiť.

# 0.8.3
Otvorenie ChatGPT z Cockpitu zruší aj čakajúce obnovenie hudby po odpojení. Časovače prehrávania sa počas pauzy zastavia.

# 0.8.2
Opravené pripojenie systémového prehliadača médií ku katalógu. Služba overuje oprávnenia po identifikácii klienta pri pripojení.

# 0.8.1
Hlavný panel číta aktuálnu skladbu priamo z prehrávača v službe a po návrate obnovuje aj stav obľúbených skladieb.

# 0.8.0
Dva režimy hlavného panelu, väčšie ovládanie pri jazde, automatické prepnutie pri projekcii, rýchle obľúbené skladby, výber vo fronte a rozbaľovacia predpoveď. Nový balík USB pre Windows s kontrolou APK podľa SHA-256.

# 0.7.0
Podpora Androidu 8+, voliteľná poloha, kontrola inštalácie na tabletoch, posuvník prehrávania, uloženie náhodného prehrávania a opakovania, návrat k hudbe po otvorení ChatGPT, čakanie na zvolený výstup a opravená verzia v diagnostike.

# 0.6.0
Ceny pre jednotlivé pobočky TANK ONO, dátum platnosti, rozlíšenie CZK a EUR, nezávislé načítanie cien a staníc, odkaz na oficiálny zoznam a ručný živý test na GitHube.

# 0.5.0
Prehľad cien v Kč/l priamo na karte TANK ONO. Rozpoznávanie odkazu, kontrola jednotiek a konfliktov a označené záložné hodnoty do 24 hodín. VersionCode 5.

# 0.4.0
Pridaný modul TANK ONO pre telefón, otvorenie stránky s cenami, lokálne výpočty vzdialenosti, uloženie zoznamu staníc a odovzdanie cieľa do máp. Hlasové povely SK a CS. VersionCode 4.

# 0.3.0
Ručné poradie skladieb, zachovanie starších zoznamov, lokálna záloha a zlúčenie, kontrola poškodených dát, testy ChatGPT launcheru a hlasového intentu. Balík sk.cockpit, versionCode 3.

# 0.2.0
Pridané priečinky cez SAF, vlastné playlisty, výber radu podľa albumu alebo playlistu z auta, filter audio výstupu, lokálna diagnostika, prepínanie SK/CS a voliteľné čítanie predpovede. Zachovaný podpis a balík, versionCode 2.

# 0.1.0 · 14. 12. 2026
Prvá osobná testovacia zostava. Media3, lokálna knižnica, mobilný dashboard, Android Auto media descriptor, obnovenie pozície, reakcie na projekciu, ChatGPT launcher, SK/CZ príkazy, predpoveď, nastavenia a export stavu. Gradle, workflow a automatizované testy.
