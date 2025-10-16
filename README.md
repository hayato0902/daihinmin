d# 大富豪アプリケーション

ルール変更対応 AI 搭載・大富豪アプリ

## 概要

プレイヤーが自由にルール（条件 × 効果）を設定できる大富豪ゲームの Web アプリケーションです。
Java バックエンド主導で開発し、フロントエンドは Chrome ブラウザ専用の最小限 UI となっています。

## 技術スタック

- **バックエンド**: Java 21 + Spring Boot 3.x
- **ビルドツール**: Gradle (Kotlin DSL)
- **通信**: WebSocket（独自平文プロトコル）
- **フロントエンド**: Chrome 専用 HTML/JS

## プロジェクト構成

```
server/                    # Javaバックエンド
  src/main/java/
    com/tus/daihinmin/
      ws/                  # WebSocket通信
      engine/              # ゲームエンジン
      rules/               # ルールエンジン
  src/main/resources/
    application.yml        # 設定ファイル
client/                    # HTMLクライアント
  index.html              # WebSocketクライアントUI
specs/                     # 仕様書
  project-requirements-document.md
```

## セットアップ

### 🐳 Docker を使う方法（推奨）

#### 前提条件

- Docker
- Docker Compose

#### 起動方法

```bash
# プロジェクトのルートディレクトリで実行
docker-compose up -d
```

これだけで、以下のサービスが起動します：

- **サーバー**: http://localhost:8080 (WebSocket)
- **クライアント**: http://localhost:3000 (Web UI)

#### 停止方法

```bash
docker-compose down
```

#### ログ確認

```bash
# 全てのログを表示
docker-compose logs -f

# サーバーのログのみ
docker-compose logs -f server

# クライアントのログのみ
docker-compose logs -f client
```

#### 再ビルド

コードを変更した場合：

```bash
docker-compose up -d --build
```

### 💻 ローカル開発環境で起動する方法

#### 前提条件

- Java 21
- Gradle 8.x 以上

#### サーバー起動

```bash
cd server
./gradlew bootRun
```

#### クライアント接続

1. サーバーを起動後、`client/index.html`を Chrome で開く
2. "接続"ボタンをクリックして WebSocket 接続
3. 部屋作成・参加・ゲーム開始の流れでプレイ

## WebSocket 通信プロトコル

### 接続・認証

```
HELLO name=プレイヤー名 [resumeToken=トークン]
WELCOME playerId=プレイヤーID resumeToken=トークン
```

### 部屋操作

```
CREATE_ROOM seats=4 ruleset=MVP
ROOM_CREATED roomId=部屋ID

JOIN roomId=部屋ID name=プレイヤー名
JOINED roomId=部屋ID playerId=プレイヤーID seat=座席番号

START roomId=部屋ID
GAME_STARTED roomId=部屋ID dealer=ディーラー order=順番
```

### ゲーム操作

```
PLAY roomId=部屋ID move=SINGLE:8S
MOVE_ACCEPTED by=プレイヤーID move=手

PASS roomId=部屋ID
MOVE_ACCEPTED by=プレイヤーID move=PASS
```

### エラー・イベント

```
ERROR code=エラーコード msg="メッセージ"
EVENT type=イベント種別 reason=理由
```

## 開発・拡張

### ルール DSL の例

```json
{
  "dslVersion": 1,
  "id": "rule.8cut",
  "name": "8切り",
  "trigger": "MOVE_APPLIED",
  "if": { "anyCard": { "rank": 8 } },
  "then": [{ "flushTrick": true }]
}
```

### テスト

```bash
cd server
./gradlew test
```

## ライセンス

学習目的のプロジェクトです。
