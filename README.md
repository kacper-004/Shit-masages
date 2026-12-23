# Vmeseges — komunikator z własnym serwerem

Vmeseges to aplikacja na Androida w stylu Messengera. Rozmowy zawsze idą przez **zdalny serwer** (dołączony lekki serwer relay `server/blisko-server.js`) — nie ma przełączania trybów. Konta zakładasz i logujesz się na serwerze (numer telefonu lub e-mail + hasło). Interfejs można przełączać między **Material 3 Expressive** a **MIUIX (HyperOS)** i dopasować niemal wszystko: motyw, paletę, zaokrąglenia, czcionki, bańki czatu i nie tylko.

## Funkcje

- **Zdalny serwer (relay)** — aplikacja zawsze łączy się z serwerem Vmeseges (laptop / VPS / Tailscale), żeby pisać z dowolnego miejsca. Wiadomości do offline'owych odbiorców czekają w kolejce na serwerze.
- **Prawdziwe konta na serwerze** — rejestracja numerem telefonu lub adresem e-mail z hasłem (na serwerze trzymany jest tylko hash scrypt), nazwą wyświetlaną, statusem, kolorem lub **zdjęciem awatara z galerii** (wspólnym dla wszystkich). Token sesji pozwala wracać bez ponownego logowania.
- **Dwa systemy designu** — przełącznik Material 3 Expressive ↔ MIUIX w ustawieniach; każdy ekran i komponent dostosowuje się do wybranego stylu.
- **Motywy i kolory** — jasny / ciemny / systemowy, 12 palet (indygo, błękit, turkus, zieleń, mech, bursztyn, pomarańcz, róża, fuksja, fiolet, grafit…), dynamiczne kolory Material You (Android 12+), czarny AMOLED.
- **Dostrajanie wyglądu** — rozmiar czcionki, zaokrąglenie rogów, animacje, styl baniek (zaokrąglone / pigułki / kompaktowe), tapeta czatu.
- **Szklany, „blurowy" interfejs** — pływający, półprzezroczysty pasek nawigacji typu pill z rozmytym tłem i miękkie rozmyte plamy kolorów w tle ekranów (onboarding, czaty, czat).
- **Ustawienia czatu** — kompaktowa lista, format 24 h, wskaźnik pisania, potwierdzenia odczytu, wysyłanie Enterem, odznaki nieprzeczytanych.
- **Powiadomienia** — dźwięk i wibracja przy nowej wiadomości.
- **Sieć** — adres i port serwera, status połączenia, hasło serwera.
- **Czat** — statusy wiadomości (wysyłanie / wysłano / dostarczono / przeczytano / błąd), wskaźnik „pisze…”, stany online/offline, usuwanie rozmów.
- **Załączniki** — zdjęcia (miniatura w bańce, pełny ekran po dotknięciu), **wiadomości głosowe nagrywane od razu w aplikacji** (mikrofon, falowanie, odtwarzanie), pliki (z nazwą i rozmiarem, otwierane w systemowej aplikacji) oraz panel emoji (do 12 MB na załącznik).

## Jak to działa

| Mechanizm | Port | Opis |
| --- | --- | --- |
| Serwer relay | TCP `42102` | Aplikacje łączą się z serwerem, który uwierzytelnia konta i przekazuje wiadomości, odczyty i „pisze…”. |

Protokół jest tekstowy (JSON): `auth` (rejestracja / logowanie / token), `profile`, `logout`, `peers`, `peer`, `msg`, `ack`, `read`, `typing`, `ping`, `pong`, `error`.

## Serwer relay

Serwer to jeden plik Node.js **bez żadnych zależności** — wystarczy Node 18+.

Najprościej: kliknij dwukrotnie **`start-server.bat`** w folderze projektu (sam znajdzie Node.js i pokaże panel statusu; można mu dopisać argumenty, np. `start-server.bat --password moje-haslo`). Panel pokazuje port, adres w Wi-Fi, adres zdalny (UPnP) i liczbę osób online. Konta zapisują się w `server/accounts.json` (z hashami haseł, plik jest w `.gitignore`).

```bash
node server/blisko-server.js                          # port 42102, bez hasła
node server/blisko-server.js --port 42102 --password moje-haslo --verbose
# albo przez zmienne środowiskowe: BLISKO_PORT, BLISKO_PASSWORD
```

Po starcie serwer wypisze swoje adresy IPv4 w sieci, np. `192.168.1.10:42102`.

W aplikacji: na ekranie logowania/rejestracji rozwiń **Serwer** i wpisz adres + port (oraz hasło serwera, jeśli ustawione). Później zmienisz to w **Ustawienia → Sieć → Serwer**. Wszyscy z tym samym adresem serwera widzą się na zakładce **Osoby**.

Domyślny adres serwera jest wpisany w jednym miejscu — stała `DEFAULT_SERVER_HOST` w `app/src/main/java/com/blisko/app/data/Models.kt`. Zmień ją (np. na adres VPS lub tunelu) i wypchnij, żeby wszystkie nowe instalacje łączyły się automatycznie; użytkownik nadal może nadpisać adres w Ustawieniach.

- **Ta sama sieć Wi-Fi:** podaj lokalny adres IP laptopa (np. `192.168.1.10`).
- **Przez internet:** serwer sam próbuje otworzyć port na routerze przez UPnP i wypisuje wtedy `ZDALNY ADRES` — jeśli router pokaże publiczny IP, wpisz go w aplikacji i działa wszędzie. Gdy UPnP nie zadziała lub router jest za CGNAT (podwójny NAT), użyj tunelu: `ngrok tcp 42102` albo Tailscale, i podaj adres tunelu.
- **Windows:** przy pierwszym uruchomieniu zezwól Node.js w zaporze (Sieci prywatne). Ręcznie: `New-NetFirewallRule -DisplayName "Vmeseges" -Direction Inbound -Protocol TCP -LocalPort 42102 -Action Allow` (PowerShell jako administrator).
- Wiadomości wysłane do osoby offline czekają w pamięci serwera i są dostarczane, gdy się zaloguje.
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
│   └── screens/            # Logowanie/Rejestracja, Czaty, Osoby, Ustawienia, Czat
└── util/                   # formatowanie czasu, dźwięk/wibracja
server/
└── blisko-server.js        # serwer relay (Node.js, zero zależności)
```

## Uprawnienia

- `INTERNET`, `ACCESS_NETWORK_STATE` — połączenie z serwerem Vmeseges.
- `VIBRATE` — wibracja przy powiadomieniach.
- `RECORD_AUDIO` — nagrywanie wiadomości głosowych w aplikacji (pytane dopiero przy pierwszej próbie nagrania).
