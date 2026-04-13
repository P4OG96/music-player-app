# Music Player App (Android)

Ein einfacher Android Music Player, den ich gebaut habe, um lokale Musik auf dem Handy abzuspielen und besser mit Android Media APIs zu arbeiten.

---

## Was die App kann

- Musikdateien aus einem ausgewählten Ordner laden
- Songs abspielen (MP3, M4A, WAV, FLAC)
- Playlist mit allen gefundenen Songs
- Suche nach Titel oder Artist
- Swipe-Gesten zum Wechseln der Songs
- Anzeige von Titel, Artist und Cover (falls vorhanden)
- Dynamischer Hintergrund basierend auf Album-Artwork
- Funktioniert mit Media3 / ExoPlayer
- Hintergrund-Playback über Service

---

## Technik

- Java (Android)
- Media3 / ExoPlayer
- RecyclerView
- Services (MediaSessionService)
- Multithreading (ExecutorService)
- SharedPreferences für gespeicherte Daten

---

## Screenshots

<table>
  <tr>
    <td align="center">
      <b>Player</b><br/>
      <img src="https://github.com/user-attachments/assets/d9606f75-a3ba-4d69-8b02-64add5bbe25e" width="250"/>
    </td>
    <td align="center">
      <b>Playlist</b><br/>
      <img src="https://github.com/user-attachments/assets/a732cc2e-a59b-47f5-8f52-befca11ba1b5" width="250"/>
    </td>
    <td align="center">
      <b>Library</b><br/>
      <img src="https://github.com/user-attachments/assets/b5b24d1b-2f24-4bbf-802c-2830b8c0e8cd" width="250"/>
    </td>
  </tr>
</table>

---

## Hinweise

- App braucht Zugriff auf lokale Dateien (Audio)
- Getestet auf Android Geräten mit lokalen Musikdateien
- Ist ein Lern-/Portfolio-Projekt

---

## Warum ich das gebaut habe

Ich wollte verstehen, wie man einen echten Music Player in Android baut – also nicht nur UI, sondern auch Playback, Background Service und Playlist-Handling.

---

## Autor

Patryk Ogorzalek
