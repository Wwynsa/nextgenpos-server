FROM golang:1.24-bookworm AS minio-build

ARG MINIO_RELEASE=RELEASE.2025-10-15T17-29-55Z
ARG MC_RELEASE=RELEASE.2025-08-13T08-35-41Z

RUN git -c http.version=HTTP/1.1 clone --depth 1 \
    --branch "${MINIO_RELEASE}" \
    https://github.com/minio/minio.git /src/minio

WORKDIR /src/minio

ENV GOPROXY=https://goproxy.cn,direct

RUN CGO_ENABLED=0 GOOS=linux GOARCH=amd64 \
    go build -tags kqueue -trimpath -o /out/minio .

RUN curl -fsSL --retry 8 --retry-all-errors --retry-delay 3 \
    "https://github.com/minio/mc/releases/download/${MC_RELEASE}/mc.linux-amd64.${MC_RELEASE}" \
    -o /out/mc \
    && chmod 0755 /out/mc

FROM debian:bookworm-slim

COPY --from=minio-build /out/minio /usr/local/bin/minio
COPY --from=minio-build /out/mc /usr/local/bin/mc

VOLUME ["/data"]
EXPOSE 9000 9001

ENTRYPOINT ["minio"]
