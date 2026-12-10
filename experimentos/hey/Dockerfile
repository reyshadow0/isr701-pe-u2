# hey (generador de carga HTTP) en un contenedor, para no instalar nada en Windows.
# Corre dentro de la red del compose: mide el sistema sin el reenvío de puertos de Docker Desktop.

FROM golang:1.26.11-alpine AS builder
RUN go install github.com/rakyll/hey@v0.1.4

FROM alpine:3.24.4
COPY --from=builder /go/bin/hey /usr/local/bin/hey
RUN adduser -S -D hey
USER hey
ENTRYPOINT ["hey"]
