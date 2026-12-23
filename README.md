# Blisko — komunikator po lokalnym Wi-Fi

Blisko to aplikacja na Androida w stylu Messengera, która działa **bez chmury** — domyślnie wiadomości lecą prosto między urządzeniami w tej samej sieci Wi-Fi (LAN), a po włączeniu trybu **Serwer** można rozmawiać przez internet, jeśli ktoś uruchomi dołączony lekki serwer relay (`server/blisko-server.js`). Interfejs można przełączać między **Material 3 Expressive** a **MIUIX (HyperOS)** i dopasować niemal wszystko: motyw, paletę, zaokrąglenia, czcionki, bańki czatu i nie tylko.

## Funkcje

- **Rozmowy w sieci lokalnej (P2P)** — automatyczne wykrywanie urządzeń (UDP broadcast) i bezpośrednia wymiana wiadomości (TCP). Bez chmury, bez konta na serwerze.
- **Tryb serwera (relay)** — zamiast Wi-Fi można połączyć się z własnym serwerem Blisko (laptop / VPS / Tailscale), żeby pisać z dowolnego miejsca. Wiadomości do offline'owych odbiorców czekają w kolejce na serwerze.
- **Konto lokalne** — rejestracja numerem telefonu lub adresem e-mail, z nazwą wyświetlaną, statusem i kolorem awatara. Wszystko zapisane tylko na urządzeniu.
- **Dwa systemy designu** — przełącznik Material 3 Expressive ↔ MIUIX w ustawieniach; każdy ekran i komponent dostosowuje się do wybranego stylu.
- **Motywy i kolory** — jasny / ciemny / systemowy, 12 palet (indygo, błękit, turkus, zieleń, mech, bursztyn, pomarańcz, róża, fuksja, fiolet, grafit…), dynamiczne kolory Material You (Android 12+), czarny AMOLED.
- **Dostrajanie wyglądu** — rozmiar czcionki, zaokrąglenie rogów, animacje, styl baniek (zaokrąglone / pigułki / kompaktowe), tapeta czatu.
- **Szklany, „blurowy" interfejs** — pływający, półprzezroczysty pasek nawigacji typu pill z rozmytym tłem i miękkie rozmyte plamy kolorów w tle ekranów (onboarding, czaty, czat).
- **Ustawienia czatu** — kompaktowa lista, format 24 h, wskaźnik pisania, potwierdzenia odczytu, wysyłanie Enterem, odznaki nieprzeczytanych.
- **Powiadomienia** — dźwięk i wibracja przy nowej wiadomości.
- **Sieć** — przełącznik Wi-Fi (LAN) / Serwer, widoczność w sieci, podgląd adresów IP, status nasłuchu i portu, ręczne dodawanie urządzenia po adresie IP (przydatne, gdy router blokuje broadcast).
- **Czat** — statusy wiadomości (wysyłanie / wysłano / dostarczono / przeczytano / błąd), wskaźnik „pisze…”, stany online/offline, usuwanie rozmów.
- **Załączniki** — zdjęcia (miniatura w bańce, pełny ekran po dotknięciu), wiadomości głosowe (nagrywanie mikrofonem i odtwarzanie z falą), pliki (z nazwą i rozmiarem, otwierane w systemowej aplikacji) oraz panel emoji. Działają w trybie LAN i przez serwer (do 12 MB na załącznik).

## Jak to działa

| Mechanizm | Port | Opis |
| --- | --- | --- |
| Wykrywanie | UDP `42100` | Urządzenia rozgłaszają się w sieci (`hello` / `probe` / `bye`) co ~2,5 s. |
| Wiadomości | TCP `42101` | Bezpośrednie połączenie do drugiego urządzenia: wiadomości, potwierdzenia, odczyty, wskaźnik pisania. |
| Serwer relay | TCP `42102` | Tryb „Serwer”: aplikacje łączą się z serwerem, który przekazuje wiadomości, odczyty i „pisze…”. |

Protokół jest tekstowy (JSON): `hello`, `probe`, `bye`, `msg`, `ack`, `read`, `typing`, `ping`, `pong`, `ok` (LAN) oraz `login`, `peers`, `peer`, `msg`, `ack`, `read`, `typing`, `ping`, `pong`, `error` (serwer).

**Wymagania sieci:** w trybie LAN oba urządzenia muszą być w tej samej podsiedzi Wi-Fi, a router nie może izolować klientów (AP isolation). Jeśli wykrywanie nie działa, dodaj urządzenie ręcznie przez „Dodaj przez adres IP”.

## Serwer relay (tryb „Serwer”)

Serwer to jeden plik Node.js **bez żadnych zależności** — wystarczy Node 18+.

Najprościej: kliknij dwukrotnie **`start-server.bat`** w folderze projektu (sam znajdzie Node.js i pokaże panel statusu; można mu dopisać argumenty, np. `start-server.bat --password moje-haslo`). Panel pokazuje port, adres w Wi-Fi, adres zdalny (UPnP) i liczbę osób online. Serwer domyślnie nie zapisuje żadnych logów — ewentualne szczegóły włączy `--verbose`.

```bash
node server/blisko-server.js                          # port 42102, bez hasła
node server/blisko-server.js --port 42102 --password moje-haslo --verbose
# albo przez zmienne środowiskowe: BLISKO_PORT, BLISKO_PASSWORD
```

Po starcie serwer wypisze swoje adresy IPv4 w sieci, np. `192.168.1.10:42102`.

W aplikacji: **Ustawienia → Sieć → Sposób łączenia: Serwer**, a potem **Serwer** i wpisz adres + port + hasło (jeśli ustawione). Wszyscy z tym samym adresem serwera widzą się na zakładce **Blisko**.

Domyślny adres serwera jest wpisany w jednym miejscu — stała `DEFAULT_SERVER_HOST` w `app/src/main/java/com/blisko/app/data/Models.kt`. Zmień ją (np. na adres VPS lub tunelu) i wypchnij, żeby wszystkie nowe instalacje łączyły się automatycznie; użytkownik nadal może nadpisać adres w Ustawieniach.

- **Ta sama sieć Wi-Fi:** podaj lokalny adres IP laptopa (np. `192.168.1.10`).
- **Przez internet:** serwer sam próbuje otworzyć port na routerze przez UPnP i wypisuje wtedy `ZDALNY ADRES` — jeśli router pokaże publiczny IP, wpisz go w aplikacji i działa wszędzie. Gdy UPnP nie zadziała lub router jest za CGNAT (podwójny NAT), użyj tunelu: `ngrok tcp 42102` albo Tailscale, i podaj adres tunelu.
- **Windows:** przy pierwszym uruchomieniu zezwól Node.js w zaporze (Sieci prywatne). Ręcznie: `New-NetFirewallRule -DisplayName "Blisko" -Direction Inbound -Protocol TCP -LocalPort 42102 -Action Allow` (PowerShell jako administrator).
- Wiadomości wysłane do osoby offline czekają w pamięci serwera i są dostarczane, gdy się zaloguje. Serwer nie zapisuje nic na dysku.
- Serwer ma być włączony cały czas, kiedy chcesz, żeby działał jak „Messenger” — może działać na laptopie, Raspberry Pi albo tanim VPS.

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
server/
└── blisko-server.js        # serwer relay (Node.js, zero zależności)
```

## Uprawnienia

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` — gniazda LAN i odczyt adresów IP.
- `CHANGE_WIFI_MULTICAST_STATE` — nasłuch broadcast/multicast (wykrywanie urządzeń).
- `VIBRATE` — wibracja przy powiadomieniach.
- `RECORD_AUDIO` — nagrywanie wiadomości głosowych (pytane dopiero przy pierwszej próbie nagrania).
