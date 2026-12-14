# 0.2.0
Gradle testDebugUnitTest lintDebug assembleRelease úspešné. 19 testov, 0 preskočených, 0 zlyhaní. Navyše oproti 0.1.0 sa overil životný cyklus playlistov, simulovaný výber albumu cez callback služby, limit záznamov, simulovaný SAF priečinok, český dialóg a neprítomný výstup. Doplnená česká predpoveď. Lint 0 chýb, 3 upozornenia (skloňovanie počtu, export služby, pravidlá prenosu pred Androidom 12). apksigner verify potvrdil v3 a zhodu certifikátu s 0.1.0. zipalign -c 4 prešiel. aapt potvrdil sk.cockpit a versionCode 2. SHA-256 APK 35ccea5ffc7a685f3e1feace1823056b51a711b6456aa2a0482535df6f97890a. Reálny USB disk, syntéza reči, aktualizácia, Android Auto, Samsung, živá predpoveď a hardvérové testy stále čakajú.

# 0.1.0 · 14. 12. 2026
Gradle 8.11.1, JDK 21, Linux. testDebugUnitTest, lintDebug a assembleRelease úspešné. V cloude sa Robolectric SDK 35 načítal z lokálnej kópie overenej SHA-512. 13 testov, 0 zlyhaní, 0 preskočených.
- 5 JVM testov pravidiel hlasu a rozhodnutí o obnovení.
- 8 Robolectric testov API 35. Úvodný dialóg a odmietnutie sprievodcu, vykreslenie oboch orientácií, simulovaný MediaStore a členenie knižnice, obnovenie radu a pozície, platná a poškodená predpoveď, zmena indexu a playWhenReady v ExoPlayer. Posledný test neoveruje dekódovanie ani počuteľný zvuk. Pri simulácii chýba systémová služba media_metrics.
- Lint 0 chýb, 9 upozornení (7 texty v kóde, export mediálnej služby, pravidlá zálohy). Kompilátor upozorňuje na staršie API.
- apksigner verify potvrdil v3, zipalign -c 4 prešiel, aapt potvrdil sk.cockpit, SDK 29–35 (min/target), versionCode 1 a Dashboard. SHA-256 APK 4ec9be123aeca3f9393491e50f79f2a731788db5e880f013ba9f39903c05f394. SHA-256 certifikátu dbf71b4e5b65e3fe2cfa760ddb83158382b073750909bceda053de8f0fe00b3c.
- Živý dotaz Open-Meteo bol v cloude odmietnutý HTTP 403. Bez testu zariadenia, emulátora Android SDK (chýba KVM), DHU a GitHub Actions. Zostávajú scenáre v NEXT_STEPS.md.
