# マルチステージビルドを使用
# ステージ1: ビルド環境
FROM gradle:8.5-jdk21 AS builder

# 作業ディレクトリを設定
WORKDIR /app

# Gradleの依存関係をキャッシュするため、まずbuild.gradle.ktsとsettings.gradle.ktsをコピー
COPY build.gradle.kts settings.gradle.kts* ./
COPY gradle gradle

# 依存関係をダウンロード（キャッシュ層として機能）
RUN gradle dependencies --no-daemon || true

# ソースコードをコピー
COPY src src

# アプリケーションをビルド
RUN gradle bootJar --no-daemon

# ステージ2: 実行環境
FROM eclipse-temurin:21-jre-alpine

# 作業ディレクトリを設定
WORKDIR /app

# ビルドステージからJARファイルをコピー
COPY --from=builder /app/build/libs/daihinmin-server.jar app.jar

# ポート8080を公開
EXPOSE 8080

# ヘルスチェック
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# アプリケーションを実行
ENTRYPOINT ["java", "-jar", "app.jar"]
