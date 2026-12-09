# Official community MinIO is source-distributed. Build a pinned upstream release.
FROM docker.m.daocloud.io/library/golang:1.24-bookworm AS build
ENV CGO_ENABLED=0 GOBIN=/out GOPROXY=https://goproxy.cn,direct GOSUMDB=off
RUN --mount=type=cache,target=/go/pkg/mod --mount=type=cache,target=/root/.cache/go-build go install github.com/minio/minio@RELEASE.2025-10-15T17-29-55Z

FROM docker.m.daocloud.io/library/alpine:3.22
COPY --from=build /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/ca-certificates.crt
RUN addgroup -g 10001 minio && adduser -D -H -u 10001 -G minio minio && mkdir /data && chown minio:minio /data
COPY --from=build /out/minio /usr/local/bin/minio
USER 10001
EXPOSE 9000 9001
VOLUME /data
ENTRYPOINT ["minio"]
CMD ["server","/data","--console-address",":9001"]
