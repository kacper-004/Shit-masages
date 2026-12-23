# Blisko — komunikator po lokalnym Wi-Fi

Blisko to aplikacja na Androida w stylu Messengera, która działa **bez serwerów i bez internetu** — wiadomości lecą prosto między urządzeniami w tej samej sieci Wi-Fi (LAN). Interfejs można przełączać między **Material 3 Expressive** a **MIUIX (HyperOS)** i dopasować niemal wszystko: motyw, paletę, zaokrąglenia, czcionki, bańki czatu i nie tylko.

## Funkcje

- **Rozmowy w sieci lokalnej (P2P)** — automatyczne wykrywanie urządzeń (UDP broadcast) i bezpośrednia wymiana wiadomości (TCP). Bez chmury, bez konta na serwerze.
- **Konto lokalne** — rejestracja numerem telefonu lub adresem e-mail, z nazwą wyświetlaną, statusem i kolorem awatara. Wszystko zapisane tylko na urządzeniu.
- **Dwa systemy designu** — przełącznik Material 3 Expressive ↔ MIUIX w ustawieniach; każdy ekran i komponent dostosowuje się do wybranego stylu.
- **Motywy i kolory** — jasny / ciemny / systemowy, 12 palet (indygo, błękit, turkus, zieleń, mech, bursztyn, pomarańcz, róża, fuksja, fiolet, grafit…), dynamiczne kolory Material You (Android 12+), czarny AMOLED.
- **Dostrajanie wyglądu** — rozmiar czcionki, zaokrąglenie rogów, animacje, styl baniek (zaokrąglone / pigułki / kompaktowe), tapeta czatu.
- **Szklany, „blurowy" interfejs** — pływający, półprzezroczysty pasek nawigacji typu pill z rozmytym tłem i miękkie rozmyte plamy kolorów w tle ekranów (onboarding, czaty, czat).
- **Ustawienia czatu** — kompaktowa lista, format 24 h, wskaźnik pisania, potwierdzenia odczytu, wysyłanie Enterem, odznaki nieprzeczytanych.
- **Powiadomienia** — dźwięk i wibracja przy nowej wiadomości.
- **Sieć** — widoczność w sieci, podgląd adresów IP, status nasłuchu i portu, ręczne dodawanie urządzenia po adresie IP (przydatne, gdy router blokuje broadcast).
- **Czat** — statusy wiadomości (wysyłanie / wysłano / dostarczono / przeczytano / błąd), wskaźnik „pisze…”, stany online/offline, usuwanie rozmów.

## Jak to działa

| Mechanizm | Port | Opis |
| --- | --- | --- |
| Wykrywanie | UDP `42100` | Urządzenia rozgłaszają się w sieci (`hello` / `probe` / `bye`) co ~2,5 s. |
| Wiadomości | TCP `42101` | Bezpośrednie połączenie do drugiego urządzenia: wiadomości, potwierdzenia, odczyty, wskaźnik pisania. |

Protokół jest tekstowy (JSON): `hello`, `probe`, `bye`, `msg`, `ack`, `read`, `typing`, `ping`, `pong`, `ok`.

**Wymagania sieci:** oba urządzenia muszą być w tej samej podsiedzi Wi-Fi, a router nie może izolować klientów (AP isolation). Jeśli wykrywanie nie działa, dodaj urządzenie ręcznie przez „Dodaj przez adres IP”.

## Budowanie

### GitHub Actions (zalecane)

Workflow znajduje się w `.github/workflows/build.yml`. Po pushu na `main` (lub uruchomieniu go ręcznie w zakładce **Actions**) buduje się APK debug i release, a pliki są dostępne jako artefakty (`blisko-debug-apk`, `blisko-release-apk`). Tag `v*` tworzy dodatkowo wydanie GitHub z załączonymi APK.

### Lokalnie

Wymagania: JDK 17+ (zalecane 21), Android SDK z platformą `android-37.0` i build-tools `36.0.0`.

```bash
export JAVA_HOME="/ścieżka/do/jdk"
export ANDROID_HOME="$HOME/Android/Sdk"
gradle assembleDebug          # lub: gradle assembleRelease
```

APK trafi do `app/build/outputs/apk/debug/` (lub `.../release/`). Release jest podpisany tylko kluczem debug przy budowaniu lokalnym bez konfiguracji podpisywania — do dystrybucji dodaj własny keystore.

## Struktura projektu

```
app/src/main/java/com/blisko/app/
├── AppController.kt        # stan aplikacji, logika czatów i sieci
├── BliskoApplication.kt
├── MainActivity.kt
├── data/                   # modele, zapis JSON
├── net/                    # wykrywanie UDP, komunikator TCP, protokół
├── ui/
│   ├── AppRoot.kt          # nawigacja: onboarding → home → czat
│   ├── theme/              # motywy Material 3 Expressive i MIUIX, ikony
│   ├── design/             # warstwa Ds* (wspólne komponenty obu stylów)
│   ├── components/
│   └── screens/            # Onboarding, Czaty, Blisko, Ustawienia, Czat
└── util/                   # formatowanie czasu, dźwięk/wibracja
```

## Uprawnienia

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` — gniazda LAN i odczyt adresów IP.
- `CHANGE_WIFI_MULTICAST_STATE` — nasłuch broadcast/multicast (wykrywanie urządzeń).
- `VIBRATE` — wibracja przy powiadomieniach.
