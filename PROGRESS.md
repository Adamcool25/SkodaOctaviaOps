# Stav
Aktuálne podpísané APK v /workspace/Cockpit-0.5.0.apk mimo Git. Zdroj a výsledky sú v lokálnej vetve work. Kľúč a heslo v privátnom adresári mimo projektu vyžadujú samostatnú zálohu pred zánikom prostredia. Nepublikovať snímku s tajomstvami. Automatické podpisovanie CI čaká na GitHub Environment secrets. Vydanie čaká na hardvérové overenie.

V tejto inštancii sú dočasné nástroje v /tmp. Na opakovanie:
```sh
export JAVA_HOME=/tmp/j/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/tmp/sdk ANDROID_USER_HOME=/tmp/androiduser GRADLE_USER_HOME=/tmp/gh
export PATH="$JAVA_HOME/bin:/tmp/g/gradle-8.11.1/bin:$PATH"
gradle -I /tmp/robo.init.gradle --offline testDebugUnitTest lintDebug assembleRelease
```
V novej inštancii postupovať podľa README alebo workflow. Dočasné cesty nepredpokladať.

0.3.0 obsahuje ručné poradie, lokálne zálohy a zlúčenie playlistov. Výsledky 25 testov a neúspešný pokus na softvérovom AVD sú v TEST_RESULTS.md. Pre ďalšie testovanie inštalácie použiť KVM alebo fyzický telefón, neopakovať rovnaký pokus na TCG. Podpis a SHA-256 overené. GitHub Actions vyžadujú odoslanie zmien do repozitára, workflow bezpečného podpisovania potrebuje samostatné tajomstvá.

Verzia 0.4.0 pridáva TANK ONO. APK a zdrojové súbory sú pripravené na posúdenie, nie sú odoslané tretej strane. Spravovaný telefón nie je dostupný z izolovanej siete cloudu. IT_REVIEW.md obsahuje žiadosť o schválený test bez deaktivácie firemných pravidiel.

0.5.0 má priamy prehľad cien s označenou zálohou. Živý web čaká na prístup, v cloude nie je pripojené zariadenie. Pre schválený test použiť podklady IT_REVIEW.md. Aktualizované APK a zdroje zostávajú v /workspace.
