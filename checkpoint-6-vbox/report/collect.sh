#!/usr/bin/env bash
# Сбор выводов для отчёта КТ6.
# Запускать на соответствующей ВМ и сохранять вывод в файл:
#   sudo bash collect.sh router   | tee router-report.txt
#   sudo bash collect.sh dhcp     | tee dhcp-report.txt
#   sudo bash collect.sh static   | tee static-report.txt
set -euo pipefail

role="${1:-}"

run() {
  echo
  echo "===== $* ====="
  "$@" 2>&1 || true
}

case "$role" in
  router)
    run ip a
    run ip r
    run sysctl net.ipv4.ip_forward
    run cat /etc/dhcp/dhcpd.conf
    run systemctl status isc-dhcp-server --no-pager
    run ss -lunp
    run dhcp-lease-list --lease
    run cat /var/lib/dhcp/dhcpd.leases
    echo
    echo "===== tcpdump (run manually in separate terminals during ping) ====="
    echo "sudo tcpdump -i enp0s3 -n port 67 or port 68"
    echo "sudo tcpdump -i enp0s8 -n icmp -c 6"
    ;;
  dhcp|client-dhcp)
    run ip a show enp0s3
    run ip r
    run cat /var/lib/dhcp/dhclient.leases
    echo
    echo "===== manual: dhclient -v enp0s3 ====="
    run ping -c 3 10.0.10.1
    run ping -c 3 10.0.20.10
    ;;
  static|client-static)
    run ip a show enp0s3
    run ip r
    run ping -c 3 10.0.20.1
    run ping -c 3 10.0.10.100
    ;;
  *)
    echo "Usage: $0 router|dhcp|static" >&2
    exit 1
    ;;
esac
