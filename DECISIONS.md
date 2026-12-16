# Rozhodnutia
* Jedna mobilná aplikácia. Java 17 a platformové Views znižujú počet pluginov a na dve adaptívne karty postačujú. Media3 ExoPlayer spravuje audio focus, wake lock a reakciu na odpojenie výstupu. MediaLibraryService obsluhuje telefón a hostiteľa. AndroidX CarConnection sleduje projekciu počas života služby.
* MediaStore pre indexované lokálne médiá. SharedPreferences pre malý stav a množiny URI. Pri vlastných zoradených playlistoch prejsť na Room. Library oddeľuje katalóg od Music. Prístup k súborom je odvodený z lokálneho katalógu, prehrávač neotvára ľubovoľné URI od ovládača.
* Weather oddeľuje polohu, geokódovanie a formátovanie. Pre trasu pridať výber bodov s časom príchodu, cache a limity dotazov. Rules lokálne interpretuje rozpoznaný text. Dashboard spúšťa externé aplikácie iba z popredia. Samostatnú kategóriu počasia posúdiť pred rozšírením na auto.

## 0.2.0
SAF poskytuje trvalý grant na čítanie vybraného stromu. Skenovanie na pozadí ukladá lokálnu vyrovnávaciu pamäť na minútu. ID prehliadanej skladby nesie aj pôvodnú skupinu, služba vždy vyhľadá URI v aktuálnom katalógu. Výber výstupu je dostupný bez čítania Bluetooth adries. Rozlíšenie straty audio výstupu od ručnej pauzy používa dôvod Media3 a štvorsekundové okno pred odpojením projekcie. Overiť v aute podľa časov exportovaných udalostí.

## 0.3.0
Členstvo playlistov ostáva v pôvodných množinách SharedPreferences. Doplnkový JSON zoznam určuje poradie. Ak chýba, aplikácia zachová poradie dostupnej knižnice a doplní odpojené položky. Import kontroluje verziu, počty, jedinečnosť a ukončenie dát pred zmenou preferencií. Neznáme URI sa neotvárajú, až zhoda s lokálne získaným katalógom ich sprístupní na prehrávanie.

### Cenník TANK ONO vo verzii 0.5.0
Jsoup 1.21.2 číta štruktúru verejného HTML bez spúšťania JavaScriptu. HTTP klient kontroluje cieľ presmerovania, veľkosť a typ dokumentu. Bez jednoznačných CZK za liter a minimálne dvoch palív sa nevytvorí nový prehľad. Pre prípad zmeny formátu zostáva dostupný pôvodný web. Lokálna záloha ukladá iba čas, odkaz a výsledné riadky.

### Ceny jednotlivých pobočiek od 0.6.0
Oficiálny web identifikuje palivá súbormi GIF. Čítame iba známe ikony v stĺpcoch označených CZK, pri cene bez hodnoty palivo vynecháme. Druhú tabuľku v EUR ignorujeme. Vzdialenosti sa počítajú nezávisle od cien. Automatické priradenie názvu OSM ku konkrétnej pobočke bez jednoznačného identifikátora by mohlo ukázať cenu inej pumpy.

## 0.8.0
CockpitPanel skladá ovládacie prvky podľa dostupnej šírky a od 660 dp používa dva stĺpce. Režim Jazda sa aktivuje pri projekcii alebo ručnej voľbe. Projekcia neprepisuje preferenciu používateľa. Tento režim vypína ilustráciu, obal, vyhľadávanie, posuvník, rozšírenú predpoveď a ponuky hlavného panelu. Nepribudol prístup k senzorom ani nové oprávnenia. Android Auto naďalej vykresľuje vlastnú mediálnu šablónu.

## 0.8.1
Služba a hlavný panel sú v rovnakom procese. Panel počas zobrazenia pozoruje aktívny Player služby na hlavnom vlákne. Zmeny skladby a obľúbené položky tak pracujú s rovnakým identifikátorom ako aktuálny zoznam služby. Výber novej skupiny a obnovenie prázdnej relácie naďalej sprostredkúva MediaController.

## 0.8.2
Katalóg povoľuje vlastnú aplikáciu, dôveryhodné systémové ovládače a Android Auto v onConnect. Samotné naviazanie služby v onGetSession ešte nepozná identitu systémového prehliadača. Staršie ovládače bez identifikácie majú cez systémový token iba základné mediálne príkazy bez prístupu ku katalógu. Test BrowserCheck používa Android MediaBrowser a MediaController vo vývojovom variante. CatalogPrivacyTest je samostatná nepovolená aplikácia pre emulátor.

## 0.8.3
Úspešné otvorenie oficiálnej aplikácie ChatGPT zruší čakajúcu obnovu aj vtedy, keď sa už hudba pozastavila pri odpojení. Príznak pending zostáva platný počas čakania na výstup a čítania knižnice. Zruší ho zahájenie prehrávania, odvolanie voľby, otvorenie ChatGPT, vypršanie času alebo chyba obnovy. Táto logika nesleduje rozhovor ani iné aplikácie. Priebežný zápis pozície sa plánuje iba počas prehrávania. Sekundová aktualizácia posuvníka sa plánuje iba pri prehrávaní v zobrazenom prehľade.

## 0.15.0
Objem paliva a cenu spracujeme desatinnou aritmetikou, zaokrúhli sa až konečná suma. Pri neznámej cene výpočet chýba. Individuálne záložky sú opt-in pre označené nahrávky. Ostatné skladby nemenia spôsob prehrávania. Poradie kariet platí pre normálne zobrazenie telefónu a nijako nerozširuje ponuku počas jazdy. Tým ostanú ovládacie prvky v predvídateľnej polohe aj po prepnutí profilu.

0.16.0 majiteľ priamo schválil TANK ONO pre Android Auto. Používame oddelenú službu kategórie POI v tom istom APK. Hudobný katalóg zostáva vyhradený pre médiá.
