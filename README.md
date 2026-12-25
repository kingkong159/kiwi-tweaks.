# 🥝 Kiwi Tweaks – Fabric-Mod für Minecraft 26.2

Client-Mod mit eigenem Kiwi-Menü (dunkles Design, grüne Akzente, Animationen).

**Menü öffnen:** Rechte Umschalttaste (Shift rechts), änderbar.

## Kategorien

| Kategorie | Was drin ist |
|---|---|
| Cosmetics | Partikel-Effekte (Heiligenschein, Aura, Spirale, Spur, Flügel, Orbit), Treffer-Effekt – nur für dich sichtbar |
| Item Settings | Item Model: Position X/Y/Z, Drehung, Größe – pro Hand und pro Item, mit Vorschau |
| Totem Settings | Eigene Totem-Pop-Animation: Stil, Animation, Größe, Position, Dauer, Farbe, Vorschau |
| Enchanting Glint | Farbe, Verlauf, Regenbogen, Stil, Tempo, Intensität, Deckkraft, Schimmer pro Item an/aus |
| PvP Modules | InvSee (legal), Armor HUD, Totem-Zähler, CPS-Anzeige, Wenig-Leben-Warnung |
| Inventory Manager | 19 Kits: speichern, laden (einräumen), umbenennen, Symbol, löschen + „Missing Items“ |
| Inventory Highlight | Beliebige Items (alle Minecraft-Items) farbig markieren – Stil, Farbe, Dicke, Gruppen |
| General Settings | Menü-Größe, Transparenz, Abdunkeln, Animationen, Akzentfarbe, Menü-Taste |

## Tasten
* Jedes Modul hat eine eigene Taste (im Menü auf den Tasten-Knopf klicken → neue Taste drücken, Esc = keine).
* ⚠ zeigt Konflikte mit anderen Tasten. ⟲ setzt zurück.
* Standard: Menü = Shift rechts, InvSee = I, Missing Items = K.

## Ehrliche Hinweise
* **InvSee:** Server schicken deinem PC nur Rüstung und Hände anderer Spieler. Mehr zeigt die Mod nicht an –
  das ganze Inventar zu lesen wäre ein Exploit. In deiner eigenen Einzelspielerwelt (oder als LAN-Gastgeber)
  siehst du das volle Inventar, weil der Server dort auf deinem PC läuft.
* **Kit laden** räumt mit normalen Inventar-Klicks ein (wie Inventar-Sortier-Mods). Manche Server verbieten das –
  dann dort nicht benutzen. Es werden nie Items erzeugt.
* **Glint-Farbe** ersetzt die Schimmer-Textur nur auf deinem PC. Falls eine Minecraft-Version das nicht erlaubt,
  zeigt das Menü einen Hinweis; Tempo und Stärke funktionieren dann trotzdem.
* Alles ist rein optisch bzw. zeigt nur Infos, die Minecraft dir sowieso gibt.

## Speicherort
* Einstellungen und Kits: `.minecraft/config/kiwi_tweaks/config.json`
* Tasten: speichert Minecraft selbst in `options.txt`

## Bauen
GitHub Actions baut die Mod automatisch (`.github/workflows/build.yml`). Die fertige Datei liegt danach unter
**Actions → letzter Lauf → Artifacts → kiwi-tweaks**.
