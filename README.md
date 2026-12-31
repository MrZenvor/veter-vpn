# ❄️ Veter VPN

[![Build APK](https://github.com/MrZenvor/veter-vpn/actions/workflows/build.yml/badge.svg)](https://github.com/MrZenvor/veter-vpn/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/MrZenvor/veter-vpn)](https://github.com/MrZenvor/veter-vpn/releases)

Зимний Android-клиент для обхода блокировок на базе **ByeDPI**. Выглядит как VPN и работает через системный VPN-интерфейс Android — но без удалённого сервера: приложение обходит DPI-блокировки провайдера прямо на устройстве.

## ⬇️ Скачать

**[VeterVPN-1.0.0.apk](https://github.com/MrZenvor/veter-vpn/releases/latest)** — скачайте и установите (разрешите установку из неизвестных источников).

## Возможности

- 🎄 Зимний интерфейс: падающий снег, ёлка, домик, кнопка включения в шапке Санты
- ⚡ Обход DPI-блокировок (ByeDPI 17.3) без своего сервера
- 🔒 Весь трафик устройства идёт через локальный VPN-интерфейс (Android `VpnService`)
- 🌐 DNS через туннель (mapdns), IPv4 + IPv6
- ⚙️ Профили обхода и свои аргументы `ciadpi`
- 🚀 Автозапуск при включении телефона
- 📊 Реальные IP и регион на главном экране

## ⚠️ Важно

ByeDPI **не меняет IP-адрес** и не шифрует трафик как классический VPN — он обходит DPI-блокировки провайдера, разделяя и запутывая пакеты запросов. Для смены IP нужен удалённый сервер (WireGuard и т.п.).

## Как это работает

```
Приложения → TUN (VpnService) → hev-socks5-tunnel → SOCKS5 127.0.0.1:1080 → ByeDPI → Интернет
```

1. `VpnService` создаёт TUN-интерфейс и заворачивает в него весь трафик (кроме самого приложения).
2. `hev-socks5-tunnel` (tun2socks) читает TUN и передаёт соединения в локальный SOCKS5.
3. `ByeDPI` применяет техники обхода DPI (split, disorder, fake, TLS record и др.) и отправляет запросы дальше.
4. DNS обслуживается через mapdns внутри туннеля.

## Профили обхода

| Профиль | Аргументы ciadpi |
|---|---|
| Стандартный | `-s1 -q1 -Y` |
| Авто-подбор | `-s1 -At -d1 -As -f-1 -t8 -r1+s` |
| Мягкий | `-s1` |
| Fake | `-f-1 -t8` |
| Свой | любые аргументы в настройках |

Если сайты не открываются — попробуйте другой профиль или свои аргументы (документация: [hufrea/byedpi](https://github.com/hufrea/byedpi)).

## Сборка из исходников

CI (GitHub Actions) собирает APK автоматически при каждом пуше в `main` и публикует его в [Releases](https://github.com/MrZenvor/veter-vpn/releases).

Локально (нужны JDK 17, Android SDK, NDK 27.2):

```bash
bash scripts/fetch-assets.sh   # зимний фон и иконка
bash scripts/build-native.sh   # ByeDPI + hev-socks5-tunnel под Android
gradle assembleRelease
```

## Архитектура репозитория

- `app/src/main/java/com/veter/vpn` — UI (Jetpack Compose), VPN-сервис, настройки
- `app/src/main/java/hev/htproxy` — JNI-биндинг туннеля (из upstream, MIT)
- `scripts/build-native.sh` — сборка нативных библиотек (NDK)
- `scripts/fetch-assets.sh` — генерируемые дизайн-ассеты
- `.github/workflows/build.yml` — сборка, подпись и публикация APK

## Лицензии и благодарности

Код проекта — MIT (см. `LICENSE`). Используются открытые компоненты (см. `NOTICE.md`):

- [ByeDPI](https://github.com/hufrea/byedpi) — hufrea, MIT
- [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) — hev, MIT
- lwip (BSD), hev-task-system (MIT), libyaml (MIT)
