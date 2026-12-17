#!/bin/sh
set -eu

case "${1:-run}" in
  run) mvn spring-boot:run ;;
  test) mvn test ;;
  build) mvn package ;;
  *) echo "Usage: ./run.sh [run|test|build]" >&2; exit 2 ;;
esac
