# 🐳 Docker コンテナ化ガイド

## 📖 作成されたファイルの説明

### 1. `server/Dockerfile`

Spring Boot アプリケーションをコンテナ化するための設計書です。

**マルチステージビルド**を採用：

- **ステージ 1（builder）**: Gradle を使ってアプリケーションをビルド
- **ステージ 2（実行環境）**: 軽量な Java 実行環境でアプリを実行

これにより、最終的なイメージサイズを小さく保ちます。

### 2. `client/Dockerfile`

HTML クライアントを nginx Web サーバーで配信するための設計書です。

軽量な Alpine Linux ベースの nginx イメージを使用しています。

### 3. `client/nginx.conf`

nginx の設定ファイルです。HTML ファイルを配信し、静的リソースのキャッシュを最適化します。

### 4. `docker-compose.yml`

複数のコンテナを一括で管理するための設定ファイルです。

**定義されているサービス**:

- `server`: WebSocket サーバー（ポート 8080）
- `client`: Web クライアント（ポート 3000）

**便利な機能**:

- サーバーが起動してからクライアントを起動（`depends_on` + `healthcheck`）
- コンテナ間通信用のネットワークを自動作成
- 異常終了時の自動再起動

### 5. `server/.dockerignore`

Docker イメージをビルドする際に除外するファイルを指定します。
ビルド済みファイルや IDE 設定などを除外することで、ビルドが高速化されます。

## 🚀 使い方

### 初回起動

```bash
# プロジェクトのルートディレクトリで実行
docker-compose up -d
```

`-d` オプションはバックグラウンドで実行します。

### アクセス方法

起動後、以下の URL にアクセスできます：

- **クライアント**: http://localhost:3000
- **サーバー（WebSocket）**: ws://localhost:8080/ws
- **ヘルスチェック**: http://localhost:8080/actuator/health

### ログの確認

```bash
# 全てのサービスのログを表示
docker-compose logs -f

# サーバーのログのみ
docker-compose logs -f server

# クライアントのログのみ
docker-compose logs -f client
```

### 停止

```bash
docker-compose down
```

コンテナを削除して停止します。

### 再起動

```bash
docker-compose restart
```

### コードを変更した場合

```bash
# 再ビルドして起動
docker-compose up -d --build
```

### コンテナの状態確認

```bash
# 実行中のコンテナを確認
docker-compose ps

# 詳細情報を確認
docker-compose top
```

### トラブルシューティング

#### サーバーが起動しない場合

```bash
# サーバーのログを確認
docker-compose logs server

# コンテナ内に入って調査
docker-compose exec server sh
```

#### ポートが既に使用されている場合

`docker-compose.yml` の `ports` セクションを編集：

```yaml
services:
  server:
    ports:
      - "8081:8080" # 左側を変更（ホスト側のポート）

  client:
    ports:
      - "3001:80" # 左側を変更
```

#### 完全にクリーンアップしたい場合

```bash
# コンテナ、ネットワーク、ボリュームを全て削除
docker-compose down -v

# イメージも削除
docker-compose down --rmi all -v
```

## 💡 コンテナ化のメリット

1. **環境の統一**: どのマシンでも同じ環境で動作
2. **簡単なセットアップ**: Java/Gradle のインストール不要
3. **クリーンな開発**: ホストマシンを汚さない
4. **本番環境への移行が簡単**: そのまま本番環境にデプロイ可能
5. **スケーラビリティ**: 複数インスタンスの起動が容易

## 📦 次のステップ

- **環境変数の設定**: `.env` ファイルで設定を管理
- **ボリュームマウント**: データの永続化
- **Docker Hub**: イメージの共有
- **Kubernetes**: より高度なオーケストレーション

## 🔍 参考コマンド

```bash
# イメージ一覧
docker images

# コンテナ一覧（全て）
docker ps -a

# 不要なイメージを削除
docker image prune

# ディスク使用量確認
docker system df
```
