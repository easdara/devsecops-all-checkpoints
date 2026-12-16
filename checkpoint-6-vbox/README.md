# Контрольная точка 6 (Финальный проект) — VirtualBox: роутер + DHCP + static

Задание (LXP): в VirtualBox создать три ВМ с Linux: `router`, `client-dhcp`, `client-static`.  
У роутера два адаптера в режиме **Internal Network** (`net-dhcp` и `net-static`), у клиентов — по одному в соответствующей сети. На роутере назначить адреса `10.0.10.1/24` и `10.0.20.1/24`, включить `ip_forward`, настроить `isc-dhcp-server` на выдачу адресов из диапазона `10.0.10.100–150` с шлюзом `10.0.10.1` в сети `net-dhcp`. Клиент `client-static` получает статический адрес `10.0.20.10/24` со шлюзом `10.0.20.1`, клиент `client-dhcp` — адрес по DHCP. Убедиться, что клиенты пингуют друг друга через роутер.

## Топология

```text
client-dhcp (enp0s3, DHCP)          router (enp0s3) 10.0.10.1/24   router (enp0s8) 10.0.20.1/24          client-static (enp0s3) 10.0.20.10/24
        10.0.10.100-150  <---- net-dhcp ---->  [ ip_forward=1, isc-dhcp-server ]  <---- net-static ---->  10.0.20.10 gw 10.0.20.1
                         gw 10.0.10.1                                                                      gw 10.0.20.1
```

## 1. Настройки VirtualBox (скриншоты для отчёта)

Для каждой ВМ сделать скриншот `Настройки -> Сеть`.

| ВМ | Адаптер 1 | Адаптер 2 |
|---|---|---|
| `router` | Internal Network, имя `net-dhcp`, тип Intel PRO/1000 MT Desktop (82540EM) | Internal Network, имя `net-static` |
| `client-dhcp` | Internal Network, имя `net-dhcp` | не используется |
| `client-static` | Internal Network, имя `net-static` | не используется |

Рекомендуемая ОС: Ubuntu Server 22.04/24.04 (имена интерфейсов `enp0s3`, `enp0s8`).

## 2. Router

### 2.1. Адреса интерфейсов (netplan)

Файл `/etc/netplan/01-router.yaml` (см. `router/01-router.yaml`):

```yaml
network:
  version: 2
  ethernets:
    enp0s3:          # net-dhcp
      dhcp4: no
      addresses: [10.0.10.1/24]
    enp0s8:          # net-static
      dhcp4: no
      addresses: [10.0.20.1/24]
```

Применить:

```bash
sudo netplan apply
ip a
```

### 2.2. Включить маршрутизацию

```bash
sudo tee /etc/sysctl.d/99-ipforward.conf >/dev/null <<'EOF'
net.ipv4.ip_forward=1
EOF
sudo sysctl --system
sysctl net.ipv4.ip_forward
```

(см. `router/99-ipforward.conf`)

### 2.3. DHCP-сервер (isc-dhcp-server)

Установка:

```bash
sudo apt update
sudo apt install -y isc-dhcp-server
```

Указать интерфейс `/etc/default/isc-dhcp-server` (см. `router/isc-dhcp-server`):

```bash
INTERFACESv4="enp0s3"
INTERFACESv6=""
```

Конфигурация `/etc/dhcp/dhcpd.conf` (см. `router/dhcpd.conf`):

```conf
default-lease-time 600;
max-lease-time 7200;
authoritative;

subnet 10.0.10.0 netmask 255.255.255.0 {
  range 10.0.10.100 10.0.10.150;
  option routers 10.0.10.1;
  option subnet-mask 255.255.255.0;
  option domain-name-servers 10.0.10.1;
}
```

Запуск:

```bash
sudo systemctl enable --now isc-dhcp-server
sudo systemctl status isc-dhcp-server --no-pager
ss -lunp | grep :67
```

## 3. client-static

Файл `/etc/netplan/01-static.yaml` (см. `client-static/01-static.yaml`):

```yaml
network:
  version: 2
  ethernets:
    enp0s3:
      dhcp4: no
      addresses: [10.0.20.10/24]
      routes:
        - to: default
          via: 10.0.20.1
      nameservers:
        addresses: [10.0.20.1]
```

```bash
sudo netplan apply
ip a show enp0s3
ip r
```

## 4. client-dhcp

Файл `/etc/netplan/01-dhcp.yaml` (см. `client-dhcp/01-dhcp.yaml`):

```yaml
network:
  version: 2
  ethernets:
    enp0s3:
      dhcp4: yes
```

```bash
sudo netplan apply
# или принудительно:
sudo dhclient -v enp0s3
ip a show enp0s3
ip r
cat /var/lib/dhcp/dhclient.leases
```

## 5. Проверка (то, что нужно в отчёт)

### На роутере

```bash
ip a
ip r
sysctl net.ipv4.ip_forward
cat /etc/dhcp/dhcpd.conf
systemctl status isc-dhcp-server --no-pager
ss -lunp | grep :67
dhcp-lease-list --lease
cat /var/lib/dhcp/dhcpd.leases
# во время пинга/запроса:
sudo tcpdump -i enp0s3 -n port 67 or port 68
sudo tcpdump -i enp0s8 -n icmp -c 6
```

### На client-dhcp

```bash
ip a show enp0s3
ip r
cat /var/lib/dhcp/dhclient.leases
dhclient -v enp0s3
ping -c 3 10.0.10.1
ping -c 3 10.0.20.10
```

### На client-static

```bash
ip a show enp0s3
ip r
ping -c 3 10.0.20.1
ping -c 3 10.0.10.100   # или фактический DHCP-адрес client-dhcp
```

## 6. Что сдать

- Скриншоты сетевых настроек ВМ в VirtualBox (router: 2 адаптера net-dhcp/net-static; client-dhcp: net-dhcp; client-static: net-static).
- Скриншоты выводов команд из раздела 5.
- (Этот репозиторий — конфиги и шаблон отчёта: `report/REPORT.md`.)

## Структура репозитория

```text
.
├── README.md
├── router/
│   ├── 01-router.yaml
│   ├── 99-ipforward.conf
│   ├── dhcpd.conf
│   └── isc-dhcp-server
├── client-dhcp/
│   └── 01-dhcp.yaml
├── client-static/
│   └── 01-static.yaml
└── report/
    ├── REPORT.md
    └── collect.sh
```
