# ONO: trasa sdílená z Mapy.com

**Proč:** při navigaci v Mapy.com vidět v autě, za kolik km po trase je další TANK ONO.

**Zvažované cesty:** (a) číst cíl z Mapy.com – nejde; (b) vybrat cíl v ONO – psaní jen při stání;
(c) sdílet z Mapy.com do ONO – jedno ťuknutí v telefonu před jízdou. **Zvoleno (c)** (27. 12. 2026).

**Chování**
- Sdílet → ONO uloží cíl (platí 12 hodin nebo do příjezdu).
- Trasu od aktuální polohy spočítá Mapy.com Routing API klíčem, který uživatel vloží v telefonu.
  Klíč je jen v telefonu, nikdy v repozitáři. Výsledek trasy se neukládá, drží se jen v paměti.
- Pumpy do 1,5 km od trasy, seřazené po trase; při sjetí z trasy se přepočítá (nejvýš 1× za minutu).
- Bez klíče, internetu nebo pumpy na trase zůstává dnešní seznam a řádek „Trasa z Mapy.com“ řekne proč.

**Mimo rozsah:** upozornění nad navigací, výběr cíle v ONO.

**Neověřeno:** co přesně posílá aplikace Mapy.com v telefonu (zkoušeno jen s odkazy z webu).
