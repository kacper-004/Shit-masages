# Vmeseges — komunikator z własnym serwerem

Vmeseges to aplikacja na Androida w stylu Messengera. Rozmowy zawsze idą przez **zdalny serwer** (dołączony lekki serwer relay `server/blisko-server.js`) — nie ma przełączania trybów. Konta zakładasz i logujesz się na serwerze (numer telefonu lub e-mail + hasło). Interfejs można przełączać między **Material 3 Expressive** a **MIUIX (HyperOS)** i dopasować niemal wszystko: motyw, paletę, zaokrąglenia, czcionki, bańki czatu i nie tylko.

## Funkcje

- **Zdalny serwer (relay) — hub + węzły brzegowe** — aplikacja sama mierzy opóźnienia i łączy się z najbliższym dostępnym węzłem (albo z wybranym ręcznie). Wszystkie węzły przekazują ruch do jednego centralnego huba, więc **konto i rozmowy są wspólne** i możesz pisać z dowolnego miejsca na świecie. Wiadomości do offline'owych odbiorców czekają w kolejce na serwerze.
- **Prawdziwe konta na serwerze** — rejestracja numerem telefonu lub adresem e-mail z hasłem (na serwerze trzymany jest tylko hash scrypt), nazwą wyświetlaną, statusem, kolorem lub **zdjęciem awatara z galerii** (wspólnym dla wszystkich). Token sesji pozwala wracać bez ponownego logowania.
- **Dwa systemy designu** — przełącznik Material 3 Expressive ↔ MIUIX w ustawieniach; każdy ekran i komponent dostosowuje się do wybranego stylu.
- **Motywy i kolory** — jasny / ciemny / systemowy, 12 palet (indygo, błękit, turkus, zieleń, mech, bursztyn, pomarańcz, róża, fuksja, fiolet, grafit…), dynamiczne kolory Material You (Android 12+), czarny AMOLED.
- **Dostrajanie wyglądu** — rozmiar czcionki, zaokrąglenie rogów, animacje, styl baniek (zaokrąglone / pigułki / kompaktowe), tapeta czatu.
- **Szklany, „blurowy" interfejs** — pływający, półprzezroczysty pasek nawigacji typu pill z rozmytym tłem i miękkie rozmyte plamy kolorów w tle ekranów (onboarding, czaty, czat).
- **Ustawienia czatu** — kompaktowa lista, format 24 h, wskaźnik pisania, potwierdzenia odczytu, wysyłanie Enterem, odznaki nieprzeczytanych.
- **Powiadomienia** — dźwięk i wibracja przy nowej wiadomości.
- **Sieć** — wybór węzła (automatycznie najbliższy / lista z opóźnieniami ms / własny adres), status połączenia, hasło serwera.
- **Czat** — statusy wiadomości (wysyłanie / wysłano / dostarczono / przeczytano / błąd), wskaźnik „pisze…”, stany online/offline, usuwanie rozmów.
- **Załączniki** — zdjęcia (miniatura w bańce, pełny ekran po dotknięciu), **wiadomości głosowe nagrywane od razu w aplikacji** (mikrofon, falowanie, odtwarzanie), pliki (z nazwą i rozmiarem, otwierane w systemowej aplikacji) oraz panel emoji (do 12 MB na załącznik).

## Jak to działa

| Mechanizm | Port | Opis |
| --- | --- | --- |
| Hub (serwer główny) | TCP `42102` | Konta, kolejki offline, routing wiadomości. Jedno źródło prawdy dla wszystkich. |
| Węzeł brzegowy (edge) | TCP `42102` (lub inny) | Lekki proxy TCP przekazujące ruch do huba — stawiasz go w kilku regionach, a aplikacja wybiera najbliższy. |

Protokół jest tekstowy (JSON): `auth` (rejestracja / logowanie / token), `profile`, `logout`, `peers`, `peer`, `msg`, `ack`, `read`, `typing`, `ping`, `pong`, `error`. Przed zalogowaniem serwer odpowiada też na `ping`/`info` wiadomością `pong` z nazwą węzła i liczbą osób online — na tym opiera się pomiar opóźnień w pickerze.

## Serwer relay

Serwer to jeden plik Node.js **bez żadnych zależności** — wystarczy Node 18+.

Najprościej: kliknij dwukrotnie **`start-server.bat`** w folderze projektu (sam znajdzie Node.js i pokaże panel statusu; można mu dopisać argumenty, np. `start-server.bat --password moje-haslo`). Panel pokazuje port, adres w Wi-Fi, adres zdalny (UPnP) i liczbę osób online. Konta zapisują się w `server/accounts.json` (z hashami haseł, plik jest w `.gitignore`).

```bash
node server/blisko-server.js                          # port 42102, bez hasła
node server/blisko-server.js --port 42102 --password moje-haslo --verbose
# albo przez zmienne środowiskowe: BLISKO_PORT, BLISKO_PASSWORD
```

Po starcie serwer wypisze swoje adresy IPv4 w sieci, np. `192.168.1.10:42102`.

### Węzły brzegowe (star: hub + edge)

Hub to zwykły `blisko-server.js` (konta, wiadomości, offline queue). Węzeł brzegowy to `server/blisko-edge.js` — zero zależności, sam tuneluje TCP do huba:

```bash
node server/blisko-edge.js --port 42102 --hub hub.example.com:42102 --name "Warszawa"
# albo: start-edge.bat --port 42102 --hub hub.example.com:42102 --name Warszawa
# zmienne środowiskowe: EDGE_PORT, EDGE_HUB, EDGE_NAME
```

Na VPS w kilku lokalizacjach uruchamiasz hub (raz) i po jednym edge'u na region. Wszystkie węzły widzą to samo konto, więc użytkownik z Polski i z Azji rozmawia ze sobą, każdy przez swój najbliższy węzeł. Hub nadal jest pojedynczym punktem awarii — na produkcji warto trzymać go na VPS z systemd i kopią `accounts.json`.

### Katalog węzłów (`servers.json`)

Lista węzłów jest w repozytorium w pliku **`servers.json`** (korzeń repo). Aplikacja pobiera ją przy starcie i przy każdym odświeżaniu (z cache, gdy offline). Format:

```json
{
  "endpoints": [
    { "id": "hub", "name": "Serwer główny", "region": "Polska", "host": "hub.example.com", "port": 42102, "hub": true },
    { "id": "waw", "name": "Warszawa", "region": "Europa", "host": "waw.example.com", "port": 42102 },
    { "id": "sgp", "name": "Singapur", "region": "Azja", "host": "sgp.example.com", "port": 42102 }
  ]
}
```

Dopóki nie masz własnego VPS, wpisz w `servers.json` i w stałej `DEFAULT_SERVER_HOST` (`app/src/main/java/com/blisko/app/data/Models.kt`) adres swojego huba (laptop + tunel `ngrok tcp 42102` też zadziała). Po zmianie w `servers.json` na `main` użytkownicy zobaczą nowe węzły po odświeżeniu.

W aplikacji: na ekranie logowania/rejestracji rozwiń **Serwer** — domyślnie wybrane jest **Automatycznie (najbliższy)** (aplikacja pinguje wszystkie węzły i wybiera najszybszy, z awaryjnym przełączaniem gdy obecny padnie). Możesz też wybrać konkretny węzeł z listy (widać opóźnienie w ms) albo **Własny serwer** (adres + port). To samo w **Ustawienia → Sieć → Serwer**. Wszyscy na tym samym koncie/hubie widzą się na zakładce **Osoby**.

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
├── blisko-server.js        # hub relay (konta, wiadomości, kolejki) — Node.js, zero zależności
└── blisko-edge.js          # węzeł brzegowy (proxy TCP do huba) — Node.js, zero zależności
servers.json                # katalog węzłów pobierany przez aplikację
```

## Uprawnienia

- `INTERNET`, `ACCESS_NETWORK_STATE` — połączenie z serwerem Vmeseges.
- `VIBRATE` — wibracja przy powiadomieniach.
- `RECORD_AUDIO` — nagrywanie wiadomości głosowych w aplikacji (pytane dopiero przy pierwszej próbie nagrania).
