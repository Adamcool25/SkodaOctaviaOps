# Žádost o posouzení testovací aplikace pro Galaxy S24 Ultra

Prosím o posouzení, zda je možné na spravovaném zařízení otestovat níže uvedenou soukromou aplikaci a případně ji zpřístupnit přes firemní katalog nebo jiné schválené testovací prostředí. Nežádám o vypnutí bezpečnostních pravidel. Projekt není oficiálním produktem Škoda Auto.

## Identifikace
- Škoda AI Cockpit 0.16.0, soubor Cockpit-0.16.0.apk, balíček sk.cockpit, versionCode 20, minimum API 26, cílové API 35.
- SHA-256 souboru `d5f448f83deef5d8b47625e51479317bee78552cf65e28ec360090414a42f72f`
- SHA-256 osobního podpisového certifikátu APK v3 `dbf71b4e5b65e3fe2cfa760ddb83158382b073750909bceda053de8f0fe00b3c`
- Ověření pomocí Android SDK Build Tools příkazem `apksigner verify --verbose --print-certs Cockpit-0.16.0.apk`. Soukromý klíč není k posouzení potřeba.

## Funkce a data
- Cockpit ONO je exportovaná CarAppService kategorie POI. HostValidator kontroluje hostitele podle pravidel AndroidX a seznamu certifikátů. Používá existující oprávnění k poloze pro jednorázové místní řazení stanic při otevření a obnovení. Webu TANK ONO neposílá polohu telefonu. Na žádost předá souřadnice zvolené stanice navigaci v Android Auto.
- Kontrola dostupné verze čte latest.json z raw.githubusercontent.com při otevření panelu nebo na vyžádání. Stahování APK zahájí uživatel. REQUEST_INSTALL_PACKAGES umožní požádat o instalaci, kterou potvrzuje uživatel v Androidu. Ověřuje se hash, podpis, balíček a číslo verze. Instalátor dostane pouze čtení URI staženého souboru.
- Místní přehrávač Media3 pro Android Auto. Exportovaná MediaLibraryService a přijímač ovládání médií. Bez úprav vozidla. Android Auto může omezit dostupnost podle zdroje instalace a profilu.
- Oprávnění APK zahrnují READ_MEDIA_AUDIO, READ_EXTERNAL_STORAGE do API 32, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, WAKE_LOCK, INTERNET, ACCESS_NETWORK_STATE, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION a vlastní podpisové oprávnění pro interní přijímače. Volitelný přístup ke složkám přes systémový výběr. RECORD_AUDIO je volitelné pro místní hlasové povely. Poloha na pozadí se nevyžaduje.
- Místně se ukládají oblíbené stanice, palivo, volba navigace, předvolby, identifikátory skladeb, zvolené složky, volitelně adresa domova, město, název výstupu, mezipaměť cen a stanic a posledních 50 diagnostických událostí. Export diagnostiky a zálohu playlistů spouští uživatel. Nešifrovaná záloha může obsahovat názvy souborů.
- Předpověď může odeslat zvolené město na geocoding-api.open-meteo.com a souřadnice města či přibližnou polohu na api.open-meteo.com. Ceník používá parser Jsoup a webové zobrazení tank-ono.cz a www.tank-ono.cz. Používá se vestavěný seznam 47 stanic. Pouze při chybě souboru servery overpass.private.coffee a overpass-api.de dostávají dotaz pro pevnou oblast kolem Česka. Polohu pro řazení stanic zpracuje telefon.
- Externí aplikace obsluhují navigaci (Google Maps, Waze, Mapy.com), systémové rozpoznávání řeči a oficiální aplikaci ChatGPT. Jejich přenosy dat a přihlášení se řídí pravidly příslušných služeb. Výchozí rozpoznávání preferuje offline režim, může však použít síť. Při testu nepoužívat firemní údaje.

## Rozsah ověření
Lokální sestavení, podpis, statická analýza a 111 místních automatizovaných testů. Živý ceník TANK ONO byl ověřen v GitHub Actions. Instalace ve spravovaném profilu a provoz na skutečném zařízení a v autě nejsou ověřeny. Prosím o doporučení povoleného zkušebního postupu.

## Změny 0.10.0
Volba Uložit zde požádá o polohu při používání aplikace. Přesná poloha je volitelná. Cockpit ukládá jediný potvrzený bod s časem a přesností v soukromých předvolbách telefonu, bez zálohování. Pěší navigace předá souřadnice Google Maps po potvrzení uživatelem. Uložené cesty mohou obsahovat adresy, města, názvy, výběr playlistu a stanice. Při načítání předpovědi odcházejí do Open-Meteo názvy měst a jejich souřadnice. Aktuální poloha pro počasí se zaokrouhluje na dvě desetinná místa. Výstrahy z feeds.meteoalarm.org používají pouze výběr země.

## Hlasové povely 0.11.0
Volba Pouze v zařízení využívá od Androidu 12 systémovou službu createOnDeviceSpeechRecognizer. Po klepnutí na hlasové tlačítko může aplikace požádat o přístup k mikrofonu. Ukončení poslechu při odchodu z panelu, projekci nebo po 15 sekundách. Aplikace neukládá nahrávku ani historii rozpoznávání. Ručně zadané fráze zůstávají v soukromých předvolbách telefonu. Pro čtení se vybírá hlas bez požadavku na síť. Samotné stažení počasí a cen vyžaduje internet.

## Hudba 0.12.0
Telefon ukládá nejvýše 12 posledních alb a playlistů a pořadí ručně upravené fronty. Poslední alba a playlisty vidí i oprávnění klienti hudebního katalogu. Značky hlasitosti zpracuje místně přehrávač. Systémová hlasitost se nemění. Žádné nové oprávnění.

## Profily a automatická noc 0.13.0
Názvy profilů a předvolby jsou uloženy v soukromých datech aplikace. Profily sdílejí přístup ke knihovně a cestám. Noc mění jen vzhled panelu. Bez nových oprávnění. Volitelný test Google DHU přes spárované ADB používá dočasné přesměrování místního portu 5277. Spouštěč je samostatná pomůcka pro Windows. Neodesílá obraz do cloudu.

## Přenos předvoleb 0.14.0
Přenosný soubor JSON do 8 KiB vybírá uživatel přes systémový dialog. Import kontroluje názvy, typy a rozsahy a vyžaduje potvrzení. Místní příznak zaznamená zjištěnou projekci bez identifikace auta. Bez dalších oprávnění. Volitelný průvodce pro Windows ověřuje SHA-256 nástrojů Google a konkrétního APK. Kontrola ovladače využívá místní seznam zařízení systému Windows. ADB se používá pouze na povoleném zařízení po potvrzení uživatelem.

## Personalizace 0.15.0
Aplikace ukládá pořadí a viditelnost karet a pozice označených nahrávek lokálně. Objem paliva zůstává v paměti obrazovky. Výpočet ceny probíhá lokálně bez nových oprávnění. Přenos předvoleb nezahrnuje záložky nahrávek ani názvy souborů.
