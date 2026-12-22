FROM postgres:18-alpine AS pg_bigm
ARG VERSION=1.2-20261118
ARG SHA256=7bd01796351ade57f8faad1587be27cfaa0a5785f3d6cadc36631a4abaa0ec09
RUN apk add --no-cache build-base icu-dev
WORKDIR /src
RUN wget -q -O pg_bigm.tar.gz https://github.com/pgbigm/pg_bigm/archive/refs/tags/v$VERSION.tar.gz \
    && echo "$SHA256  pg_bigm.tar.gz" | sha256sum -c \
    && tar xzf pg_bigm.tar.gz --strip-components=1
# 공식 이미지의 LLVM 설정을 따르면 clang까지 설치해야 한다
RUN make USE_PGXS=1 with_llvm=no install DESTDIR=/out

FROM postgres:18-alpine
COPY --from=pg_bigm /out /
