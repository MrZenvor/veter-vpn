# Third-party components

Veter VPN bundles and builds upon the following open-source components:

## ByeDPI (engine)
- Upstream: https://github.com/hufrea/byedpi
- Author: hufrea
- License: MIT
- Compiled as a native executable (packaged as libbyedpi.so) and run as a local
  SOCKS5 proxy that applies DPI-bypass techniques.

## hev-socks5-tunnel (tun2socks)
- Upstream: https://github.com/heiher/hev-socks5-tunnel
- Author: hev
- License: MIT
- Built as libhev-socks5-tunnel.so; routes the Android VpnService TUN interface
  into the local ByeDPI SOCKS5 proxy. The Java JNI binding
  `app/src/main/java/hev/htproxy/TProxyService.java` is taken from upstream.

### hev-socks5-tunnel submodules
- hev-task-system — https://github.com/heiher/hev-task-system — MIT
- lwip — https://github.com/lwip-tcpip/lwip — BSD-style (SICS)
- yaml — https://github.com/yaml/libyaml — MIT

## Android Open Source Project
- Material icon path data (settings gear) — Apache License 2.0

## Design assets
- Winter background and app icon generated for this project (see assets/sources.json).
