# Отчёт — КТ6 (VirtualBox: router + DHCP + static)

## 1. Сетевые настройки ВМ (скриншоты VirtualBox)

Вставить скриншоты:

- `router` — Адаптер 1: Internal Network, `net-dhcp`; Адаптер 2: Internal Network, `net-static`.
- `client-dhcp` — Адаптер 1: Internal Network, `net-dhcp`.
- `client-static` — Адаптер 1: Internal Network, `net-static`.

## 2. Выводы команд

### Router

#### `ip a`
```
(вставить вывод)
```

#### `ip r`
```
(вставить вывод)
```

#### `sysctl net.ipv4.ip_forward`
```
(вставить вывод)
```

#### `cat /etc/dhcp/dhcpd.conf`
```
(вставить вывод)
```

#### `systemctl status isc-dhcp-server --no-pager`
```
(вставить вывод)
```

#### `ss -lunp | grep :67`
```
(вставить вывод)
```

#### `dhcp-lease-list --lease` / `cat /var/lib/dhcp/dhcpd.leases`
```
(вставить вывод)
```

#### `tcpdump -i enp0s3 -n port 67 or port 68`
```
(вставить вывод)
```

#### `tcpdump -i enp0s8 -n icmp -c 6`
```
(вставить вывод)
```

### client-dhcp

#### `ip a show enp0s3`
```
(вставить вывод)
```

#### `ip r`
```
(вставить вывод)
```

#### `cat /var/lib/dhcp/dhclient.leases`
```
(вставить вывод)
```

#### `dhclient -v enp0s3`
```
(вставить вывод)
```

#### `ping -c 3 10.0.10.1`
```
(вставить вывод)
```

#### `ping -c 3 10.0.20.10`
```
(вставить вывод)
```

### client-static

#### `ip a show enp0s3`
```
(вставить вывод)
```

#### `ip r`
```
(вставить вывод)
```

#### `ping -c 3 10.0.20.1`
```
(вставить вывод)
```

#### `ping -c 3 10.0.10.100` (или фактический адрес client-dhcp)
```
(вставить вывод)
```

## 3. Результат

- [ ] `client-dhcp` получил адрес из диапазона `10.0.10.100–150` по DHCP.
- [ ] `client-static` имеет адрес `10.0.20.10/24`, шлюз `10.0.20.1`.
- [ ] `client-dhcp` пингует `10.0.10.1` и `10.0.20.10`.
- [ ] `client-static` пингует `10.0.20.1` и адрес `client-dhcp`.
- [ ] Пинги между клиентами проходят через роутер (`ip_forward=1`).
