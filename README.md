# 大富豪アプリケーション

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

# 🎴 大富豪アプリケーション

WebSocket 通信で動作するリアルタイム対戦型トランプゲーム

<div align="center">

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-green.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-Educational-blue.svg)](LICENSE)

[🚀 クイックスタート](#-docker-を使う方法推奨) | [📖 ドキュメント](#-詳細なアーキテクチャ) | [🎮 使い方](#-ゲームの遊び方)

</div>

---

## 📋 目次

- [概要](#-概要)
- [主な機能](#-主な機能)
- [技術スタック](#️-技術スタック)
- [プロジェクト構成](#-プロジェクト構成)
- [セットアップ](#-セットアップ)
- [ゲームの遊び方](#-ゲームの遊び方)
- [アーキテクチャ](#-詳細なアーキテクチャ)
- [通信プロトコル](#-websocket-通信プロトコル)
- [開発ガイド](#-開発ガイド)

---

## 🎯 概要

このプロジェクトは、**Java 21 + Spring Boot 3.x**で構築された、リアルタイム対戦可能な大富豪（トランプゲーム）の Web アプリケーションです。

### 🌟 プロジェクトの特徴

- **WebSocket ベースのリアルタイム通信**: 遅延の少ないゲームプレイ体験
- **柔軟なルールエンジン**: 将来的にカスタムルールを追加可能な設計
- **自動プレイ機能**: AI 対戦相手との練習モード
- **再接続対応**: 接続が切れても、ゲーム状態を復元可能
- **Docker コンテナ化**: 環境構築が簡単

---

## ✨ 主な機能

### ゲーム機能

- ✅ **4 人対戦**: 最大 4 人までのマルチプレイヤーゲーム
- ✅ **特殊ルール**: 革命、8 切り、J バック（縛り）に対応
- ✅ **自動プレイモード**: CPU プレイヤーとの対戦練習
- ✅ **リアルタイム同期**: WebSocket による即座の状態更新

### 技術機能

- ✅ **セッション管理**: resumeToken による再接続サポート
- ✅ **ヘルスチェック**: コンテナの自動監視と再起動
- ✅ **ログ出力**: デバッグ用の詳細なログ記録
- ✅ **エラーハンドリング**: 適切なエラーメッセージとリカバリ

---

## 🛠️ 技術スタック

### バックエンド

| 技術             | バージョン | 用途                           |
| ---------------- | ---------- | ------------------------------ |
| Java             | 21         | プログラミング言語             |
| Spring Boot      | 3.2.0      | アプリケーションフレームワーク |
| Spring WebSocket | 3.2.0      | WebSocket 通信                 |
| Gradle           | 8.5+       | ビルドツール（Kotlin DSL）     |
| SLF4J + Logback  | -          | ロギング                       |

### フロントエンド

| 技術              | 用途                       |
| ----------------- | -------------------------- |
| HTML5             | UI 構造                    |
| JavaScript (ES6+) | WebSocket クライアント実装 |
| CSS3              | スタイリング               |
| nginx             | 静的ファイル配信           |

### インフラ

| 技術           | 用途               |
| -------------- | ------------------ |
| Docker         | コンテナ化         |
| Docker Compose | マルチコンテナ管理 |
| Alpine Linux   | 軽量ベースイメージ |

---

## 📁 プロジェクト構成

```
daihinmin2/
├── 📄 README.md                        # このファイル
├── 📄 DOCKER_GUIDE.md                  # Docker詳細ガイド
├── 📄 project-requirements-document.md # プロジェクト要件定義書（PRD）
├── 🐳 docker-compose.yml               # Dockerコンテナ設定
│
├── 📂 server/                          # バックエンド（Java）
│   ├── 🐳 Dockerfile                   # サーバー用Docker設定
│   ├── 📄 build.gradle.kts             # Gradleビルド設定
│   ├── 📄 settings.gradle.kts          # Gradleプロジェクト設定
│   ├── 🔧 gradlew                      # Gradle Wrapper（Unix）
│   ├── 🔧 gradlew.bat                  # Gradle Wrapper（Windows）
│   │
│   └── 📂 src/
│       ├── 📂 main/
│       │   ├── 📂 java/com/tus/daihinmin/
│       │   │   ├── 📄 DaihinminApplication.java  # メインクラス
│       │   │   │
│       │   │   ├── 📂 ws/              # WebSocket通信層
│       │   │   │   ├── GameWebSocketHandler.java   # WebSocketメッセージハンドラ
│       │   │   │   ├── SessionManager.java         # セッション管理（再接続対応）
│       │   │   │   └── WebSocketConfig.java        # WebSocket設定
│       │   │   │
│       │   │   ├── 📂 engine/          # ゲームエンジン
│       │   │   │   ├── GameEngine.java             # ゲームロジック制御
│       │   │   │   ├── RoomManager.java            # 部屋管理（作成・参加）
│       │   │   │   ├── Card.java                   # トランプカードクラス
│       │   │   │   ├── Move.java                   # 手（プレイ）クラス
│       │   │   │   └── AutoPlayAgent.java          # AI自動プレイ
│       │   │   │
│       │   │   └── 📂 rules/           # ルールエンジン
│       │   │       └── RuleEngine.java             # ルール評価（将来拡張用）
│       │   │
│       │   └── 📂 resources/
│       │       └── application.yml     # Spring Boot設定
│       │
│       └── 📂 test/                    # テストコード
│           └── 📂 java/...
│
├── 📂 client/                          # フロントエンド（HTML/JS）
│   ├── 🐳 Dockerfile                   # クライアント用Docker設定
│   ├── 📄 nginx.conf                   # nginx設定
│   └── 📄 index.html                   # WebSocketクライアントUI
│
└── 📂 specs/                           # 仕様書
    └── project-requirements-document.md
```

### 📦 主要コンポーネントの役割

#### **WebSocket 通信層** (`ws/`)

- `GameWebSocketHandler`: クライアントからのメッセージを受信し、適切な処理に振り分け
- `SessionManager`: プレイヤーセッションの管理と再接続処理
- `WebSocketConfig`: WebSocket エンドポイント（`/ws`）の設定

#### **ゲームエンジン** (`engine/`)

- `GameEngine`: ゲームの初期化、手の合法性チェック、状態更新
- `RoomManager`: ゲームルームの作成、プレイヤーの参加管理
- `Card`: トランプカードの表現（スート・ランク）
- `Move`: プレイヤーの手（シングル、ペア、階段など）
- `AutoPlayAgent`: AI 自動プレイの実装

#### **ルールエンジン** (`rules/`)

- `RuleEngine`: カスタムルールの評価システム（将来拡張用）

---

## 🚀 セットアップ

### 🐳 Docker を使う方法（推奨）

Docker を使えば、Java・Gradle のインストール不要で簡単に起動できます。

#### 📋 前提条件

- [Docker Desktop](https://www.docker.com/products/docker-desktop) がインストール済み
- Docker Compose が使用可能（Docker Desktop に含まれます）

#### ⚡ 起動手順

```bash
# 1. プロジェクトのルートディレクトリに移動
cd /path/to/daihinmin2

# 2. コンテナをビルド＆起動（初回は数分かかります）
docker-compose up -d --build

# 3. ログで起動状況を確認
docker-compose logs -f
```

#### 🌐 アクセス方法

起動が完了したら、以下の URL にアクセスできます：

| サービス               | URL                                   | 説明                         |
| ---------------------- | ------------------------------------- | ---------------------------- |
| **ゲームクライアント** | http://localhost:3000                 | Web ブラウザでゲームをプレイ |
| **WebSocket サーバー** | ws://localhost:8080/ws                | バックエンド API             |
| **ヘルスチェック**     | http://localhost:8080/actuator/health | サーバー状態確認             |

#### 🛑 停止・削除

```bash
# コンテナを停止
docker-compose down

# コンテナ＋ボリューム＋イメージをすべて削除
docker-compose down -v --rmi all
```

#### 🔄 コード変更後の再ビルド

```bash
# 変更を反映して再起動
docker-compose up -d --build
```

#### 📊 ログ確認

```bash
# 全サービスのログをリアルタイム表示
docker-compose logs -f

# サーバーのログのみ
docker-compose logs -f server

# クライアントのログのみ
docker-compose logs -f client

# 最新100行のみ表示
docker-compose logs --tail=100 server
```

---

### 💻 ローカル開発環境で起動する方法

Docker を使わず、直接ローカル環境で実行する方法です。

#### 📋 前提条件

- **Java 21** がインストール済み
  ```bash
  # バージョン確認
  java -version
  # java version "21.x.x" が表示されればOK
  ```
- **Gradle 8.x 以上** （Gradle Wrapper を使うので不要な場合もあり）

#### ⚡ サーバー起動

```bash
# 1. serverディレクトリに移動
cd server

# 2. Gradleでビルド＆起動
./gradlew bootRun

# Windowsの場合
gradlew.bat bootRun
```

サーバーが起動すると、以下のようなログが表示されます：

```
Started DaihinminApplication in X.XXX seconds
```

#### 🌐 クライアント接続

1. **ブラウザでクライアントを開く**

   - `client/index.html` を Chrome ブラウザで開く
   - または、`file:///path/to/daihinmin2/client/index.html` を直接アクセス

2. **WebSocket に接続**

   - プレイヤー名を入力
   - 「接続」ボタンをクリック
   - 接続状態が「接続中」になれば OK

3. **ゲーム開始**
   - 「部屋に入る」ボタンで部屋を作成/参加
   - 4 人揃ったら「ゲーム開始」ボタンでスタート

#### 🧪 テスト実行

```bash
cd server
./gradlew test

# テストレポートの生成
./gradlew test --info
# 結果: build/reports/tests/test/index.html
```

---

## 🎮 ゲームの遊び方

### 基本的な流れ

```
1. 接続 → 2. 部屋作成/参加 → 3. ゲーム開始 → 4. プレイ → 5. 結果
```

### 📝 詳細手順

#### 1️⃣ **接続**

- プレイヤー名を入力して「接続」ボタンをクリック
- 接続成功すると、プレイヤー ID と resumeToken が発行されます

#### 2️⃣ **部屋の作成・参加**

**新しい部屋を作成する場合：**

- 部屋 ID 欄を空欄にして「部屋に入る」ボタンをクリック
- 自動的に新しい部屋が作成され、部屋 ID が表示されます

**既存の部屋に参加する場合：**

- 部屋 ID 欄に参加したい部屋 ID を入力
- 「部屋に入る」ボタンをクリック

#### 3️⃣ **ゲーム開始**

- 4 人全員が部屋に入ったら、各プレイヤーが「ゲーム開始」ボタンをクリック
- 全員が開始ボタンを押すと、ゲームが始まります
- 手札が配られ、ダイヤの 3 を持っているプレイヤーから開始

#### 4️⃣ **カードをプレイ**

**カードの出し方：**

- 入力欄にカードを指定（例: `8S` = スペードの 8）
- 「出す」ボタンをクリック

**出せる手の種類：**
| 手の種類 | 入力例 | 説明 |
|---------|-------|------|
| シングル | `8S` | カード 1 枚 |
| ペア | `8S,8D` | 同じランク 2 枚 |
| トリプル | `8S,8D,8H` | 同じランク 3 枚 |
| クアドラプル | `8S,8D,8H,8C` | 同じランク 4 枚（革命発動） |
| 階段 | `3H,4S,5D` | 連続する 3 枚以上 |

**カードの表記：**

- **ランク**: `3`, `4`, `5`, `6`, `7`, `8`, `9`, `T`(10), `J`, `Q`, `K`, `A`, `2`
- **スート**: `S`(スペード ♠), `H`(ハート ♥), `D`(ダイヤ ♦), `C`(クラブ ♣)
- **例**: `AS` = エースのスペード、`2H` = 2 のハート

#### 5️⃣ **パスする**

- カードを出せない、または出したくない場合は「パス」ボタンをクリック
- 全員がパスすると場が流れ、最後にカードを出したプレイヤーから再開

#### 6️⃣ **特殊ルール**

| ルール       | 発動条件                   | 効果                                     |
| ------------ | -------------------------- | ---------------------------------------- |
| **革命**     | 4 枚出し or 5 枚以上の階段 | カードの強弱が逆転（2 が最弱、3 が最強） |
| **8 切り**   | 8 を含む手を出す           | 場が流れる                               |
| **J バック** | J を含む手を出す           | 革命効果を一時的に反転                   |

#### 7️⃣ **ゲーム終了**

- 手札が無くなった順に順位が確定
- 1 位から順に「〇位でゴール」と表示されます
- 最終順位が表示されたらゲーム終了

### 🤖 自動プレイ機能

- 「自動プレイ開始」ボタンをクリックすると、AI が自動でプレイします
- 練習やテストに便利です
- 「自動プレイ停止」ボタンで手動操作に戻ります

---

## 🏗️ 詳細なアーキテクチャ

### システム構成図

```
┌─────────────────────────────────────────────────────────────┐
│                    クライアント（Webブラウザ）                  │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  index.html (JavaScript WebSocketクライアント)          │ │
│  │  - UI表示 / ユーザー入力処理                            │ │
│  │  - WebSocket接続管理                                    │ │
│  │  - ゲーム状態の表示                                      │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                              ↕ WebSocket (ws://localhost:8080/ws)
┌─────────────────────────────────────────────────────────────┐
│              サーバー（Spring Boot WebSocketサーバー）         │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  WebSocket通信層 (ws/)                                  │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ GameWebSocketHandler                             │  │ │
│  │  │ - メッセージ受信・送信                            │  │ │
│  │  │ - プロトコルパース (KEY=VALUE形式)                 │  │ │
│  │  │ - ルーティング（type別に処理分岐）                 │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ SessionManager                                   │  │ │
│  │  │ - resumeTokenによるセッション管理                  │  │ │
│  │  │ - プレイヤー認証・再接続                           │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  └────────────────────────────────────────────────────────┘ │
│                              ↕                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  ゲームエンジン (engine/)                               │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ RoomManager                                      │  │ │
│  │  │ - 部屋の作成・管理                                │  │ │
│  │  │ - プレイヤーの参加・退出                           │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ GameEngine                                       │  │ │
│  │  │ - ゲーム初期化（カード配布）                       │  │ │
│  │  │ - 手の合法性チェック                              │  │ │
│  │  │ - 状態管理（革命・Jバック・8切り）                 │  │ │
│  │  │ - 勝敗判定                                        │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ Card / Move                                      │  │ │
│  │  │ - カード・手の表現                                │  │ │
│  │  │ - 強弱判定ロジック                                │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ AutoPlayAgent                                    │  │ │
│  │  │ - AI自動プレイ                                    │  │ │
│  │  │ - 合法手の選択                                    │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  └────────────────────────────────────────────────────────┘ │
│                              ↕                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  ルールエンジン (rules/)                                │ │
│  │  ┌──────────────────────────────────────────────────┐  │ │
│  │  │ RuleEngine                                       │  │ │
│  │  │ - カスタムルールDSL評価（将来拡張用）              │  │ │
│  │  │ - 条件チェック・効果適用                           │  │ │
│  │  └──────────────────────────────────────────────────┘  │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

### データフロー

#### 1. **接続フロー**

```
Client                  Server
  │                       │
  ├─ HELLO ─────────────→│ SessionManager.createSession()
  │                       │ resumeToken生成
  │←────────── WELCOME ──┤ playerId + resumeToken返却
  │                       │
```

#### 2. **ゲーム開始フロー**

```
Client 1-4              Server
  │                       │
  ├─ CREATE_ROOM ───────→│ RoomManager.createRoom()
  │←────── ROOM_CREATED ─┤
  │                       │
  ├─ JOIN ──────────────→│ RoomManager.joinRoom()
  │←────────── JOINED ───┤ 全員に通知
  │                       │
  ├─ START ─────────────→│ 全員の開始リクエスト待ち
  │                       │
  │←───── GAME_STARTED ──┤ GameEngine.initializeGame()
  │    (手札配布)         │ カードをシャッフル・配布
  │                       │
```

#### 3. **プレイフロー**

```
Client                  Server
  │                       │
  ├─ PLAY move=8S ─────→│ GameEngine.isLegalMove()
  │                       │ ├─ 手番チェック
  │                       │ ├─ カード所持チェック
  │                       │ ├─ 強弱比較
  │                       │ └─ 特殊ルール評価
  │                       │
  │←────── MOVE_PLAYED ──┤ 全員にブロードキャスト
  │    (全員に通知)       │ ├─ 手札更新
  │                       │ ├─ 特殊効果発動
  │←── SPECIAL_EFFECT ───┤ └─ 次プレイヤー設定
  │                       │
```

### クラス図（主要部分）

```
┌─────────────────────────────────────────────────────────────┐
│                     WebSocket層                              │
├─────────────────────────────────────────────────────────────┤
│ GameWebSocketHandler                                         │
│ ├─ handleTextMessage(session, message)                      │
│ ├─ handleHello()                                            │
│ ├─ handleCreateRoom()                                       │
│ ├─ handleJoin()                                             │
│ ├─ handleStart()                                            │
│ ├─ handlePlay()                                             │
│ └─ handlePass()                                             │
└─────────────────────────────────────────────────────────────┘
                              │ uses
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                     エンジン層                                │
├─────────────────────────────────────────────────────────────┤
│ RoomManager                                                  │
│ ├─ createRoom(seats, ruleset): GameRoom                     │
│ ├─ joinRoom(roomId, playerId): boolean                      │
│ └─ GameRoom                                                  │
│     ├─ roomId: String                                       │
│     ├─ players: Map<Integer, Player>                        │
│     └─ state: GameState (WAITING/PLAYING/FINISHED)          │
├─────────────────────────────────────────────────────────────┤
│ GameEngine                                                   │
│ ├─ initializeGame(roomId, playerIds): GameContext          │
│ ├─ isLegalMove(moveStr, context): boolean                  │
│ ├─ applyMove(playerId, moveStr, context): GameResult       │
│ └─ GameContext                                              │
│     ├─ playerHands: Map<String, List<Card>>                │
│     ├─ currentPlayerId: String                              │
│     ├─ lastMove: Move                                       │
│     ├─ revolutionActive: boolean                            │
│     ├─ jBackActive: boolean                                 │
│     └─ playerRankings: Map<String, Integer>                 │
├─────────────────────────────────────────────────────────────┤
│ Card                                                         │
│ ├─ suit: Suit (SPADES/HEARTS/DIAMONDS/CLUBS)               │
│ ├─ rank: Rank (THREE...TWO)                                │
│ └─ fromString(cardStr): Card                                │
├─────────────────────────────────────────────────────────────┤
│ Move                                                         │
│ ├─ type: Type (SINGLE/PAIR/TRIPLE/QUADRUPLE/SEQUENCE)      │
│ ├─ cards: List<Card>                                        │
│ ├─ isValid(): boolean                                       │
│ └─ isStrongerThan(other, revolution, jBack): boolean        │
└─────────────────────────────────────────────────────────────┘
```

---

## 📡 WebSocket 通信プロトコル

このアプリケーションは、独自の平文プロトコルを使用して WebSocket 通信を行います。

### メッセージフォーマット

**基本形式**: `KEY=VALUE` をスペース区切り。`type` は必須。

```
type=メッセージタイプ param1=値1 param2=値2 ...
```

### 📥 クライアント → サーバー（送信メッセージ）

#### 1. **HELLO** - 初回接続・認証

```
type=HELLO name=プレイヤー名 [resumeToken=トークン]
```

- `name`: プレイヤー名（必須）
- `resumeToken`: 再接続用トークン（任意、初回は不要）

**応答**: `WELCOME`

---

#### 2. **CREATE_ROOM** - 部屋作成

```
type=CREATE_ROOM seats=4 ruleset=MVP
```

- `seats`: 最大座席数（デフォルト: 4）
- `ruleset`: ルールセット名（デフォルト: MVP）

**応答**: `ROOM_CREATED`

---

#### 3. **JOIN** - 部屋参加

```
type=JOIN roomId=部屋ID name=プレイヤー名
```

- `roomId`: 参加する部屋の ID（必須）
- `name`: プレイヤー名（必須）

**応答**: `JOINED`

---

#### 4. **JOIN_OR_CREATE** - 部屋参加または作成

```
type=JOIN_OR_CREATE roomId=部屋ID name=プレイヤー名 seats=4 ruleset=MVP
```

- 部屋が存在すれば参加、存在しなければ作成
- `roomId`: 部屋 ID（必須）
- `name`: プレイヤー名（必須）
- `seats`: 最大座席数（作成時のみ）
- `ruleset`: ルールセット（作成時のみ）

**応答**: `ROOM_CREATED` + `JOINED` または `JOINED`

---

#### 5. **START** - ゲーム開始リクエスト

```
type=START roomId=部屋ID
```

- 全プレイヤーが送信するまで待機
- 全員がリクエストしたらゲーム開始

**応答**: `START_ACKNOWLEDGED` → `GAME_STARTED`（全員揃ったら）

---

#### 6. **PLAY** - カードをプレイ

```
type=PLAY roomId=部屋ID move=SINGLE:8S
```

- `move`: 手の指定（形式: `タイプ:カード1,カード2,...`）
  - `SINGLE:8S` - シングル
  - `PAIR:8S,8D` - ペア
  - `TRIPLE:8S,8D,8H` - トリプル
  - `QUADRUPLE:8S,8D,8H,8C` - クアドラプル（革命）
  - `SEQUENCE:3H,4S,5D` - 階段

**応答**: `MOVE_PLAYED`（成功時） または `ERROR`（失敗時）

---

#### 7. **PASS** - パス

```
type=PASS roomId=部屋ID
```

**応答**: `MOVE_PLAYED`（move=PASS）

---

#### 8. **AUTO_PLAY** - 自動プレイ切り替え

```
type=AUTO_PLAY enable=true
```

- `enable`: `true`（有効） / `false`（無効）

**応答**: `AUTO_PLAY_ENABLED` または `AUTO_PLAY_DISABLED`

---

#### 9. **HEARTBEAT** - 心拍送信

```
type=HEARTBEAT
```

- 15 秒ごとに送信して接続維持

**応答**: `PONG`

---

### 📤 サーバー → クライアント（受信メッセージ）

#### 1. **WELCOME** - 接続成功

```
type=WELCOME playerId=p1234567890 resumeToken=token_1234567890_0.123
```

- `playerId`: サーバーが割り当てたプレイヤー ID
- `resumeToken`: 再接続用トークン（保存推奨）

---

#### 2. **ROOM_CREATED** - 部屋作成完了

```
type=ROOM_CREATED roomId=R1234567890
```

- `roomId`: 作成された部屋の ID

---

#### 3. **JOINED** - 部屋参加完了

```
type=JOINED roomId=R1234567890 playerId=p1234567890 seat=1 playerName=Alice
```

- `roomId`: 部屋 ID
- `playerId`: プレイヤー ID
- `seat`: 座席番号（1〜4）
- `playerName`: プレイヤー名

---

#### 4. **PLAYER_JOINED** - 他プレイヤーの参加通知

```
type=PLAYER_JOINED playerId=p9876543210 seat=2 playerName=Bob
```

---

#### 5. **START_REQUESTED** - 開始リクエスト通知

```
type=START_REQUESTED playerId=p1234567890 count=2 total=4
```

- `count`: 現在のリクエスト数
- `total`: 必要なリクエスト数

---

#### 6. **GAME_STARTED** - ゲーム開始

```
type=GAME_STARTED roomId=R1234567890 hand=3D,5H,7S,8C,... currentPlayer=p1234567890 currentPlayerName=Alice
```

- `hand`: 自分の手札（カンマ区切り）
- `currentPlayer`: 現在の手番プレイヤー ID
- `currentPlayerName`: 現在の手番プレイヤー名

---

#### 7. **MOVE_PLAYED** - 手のプレイ通知

```
type=MOVE_PLAYED by=p1234567890 byName=Alice move=SINGLE:8S currentPlayer=p9876543210 currentPlayerName=Bob gameStatus=revolution=false jback=false sequence=false
```

- `by`: プレイしたプレイヤー ID
- `byName`: プレイヤー名
- `move`: プレイされた手（`PASS`の場合はパス）
- `currentPlayer`: 次の手番プレイヤー ID
- `currentPlayerName`: 次の手番プレイヤー名
- `gameStatus`: ゲーム状態（革命・J バック・階段の有効状態）

---

#### 8. **SPECIAL_EFFECT** - 特殊効果発動

```
type=SPECIAL_EFFECT effect=REVOLUTION active=true
```

- `effect`: 効果タイプ
  - `REVOLUTION` - 革命
  - `EIGHT_CUT` - 8 切り
  - `JBACK` - J バック
- `active`: 有効状態（`true` / `false`）

---

#### 9. **FIELD_CLEARED** - 場が流れた

```
type=FIELD_CLEARED
```

- 全員がパスして場がクリアされた

---

#### 10. **CARDS_REMAINING** - 残り手札数通知

```
type=CARDS_REMAINING playerId=p1234567890 count=5
```

---

#### 11. **PLAYER_FINISHED** - プレイヤー上がり

```
type=PLAYER_FINISHED playerId=p1234567890 playerName=Alice rank=1
```

- `rank`: 順位（1 位、2 位、...）

---

#### 12. **GAME_FINISHED** - ゲーム終了

```
type=GAME_FINISHED
```

---

#### 13. **FINAL_RANKINGS** - 最終順位

```
type=FINAL_RANKINGS rankings={p1=1, p2=2, p3=3, p4=4}
```

---

#### 14. **ERROR** - エラー通知

```
type=ERROR code=ILLEGAL_MOVE msg="It's not your turn"
```

- `code`: エラーコード
  - `NOT_AUTHENTICATED` - 認証されていない
  - `MISSING_PARAMS` - 必須パラメータ不足
  - `ROOM_NOT_FOUND` - 部屋が存在しない
  - `ROOM_FULL` - 部屋が満員
  - `ILLEGAL_MOVE` - 不正な手
  - `INVALID_PASS` - パスできない
  - 他多数...
- `msg`: エラーメッセージ

---

#### 15. **PONG** - ハートビート応答

```
type=PONG
```

---

### 通信シーケンス例

#### ケース 1: 新規ゲーム開始まで

```
Client A                Server                Client B
   │                      │                      │
   ├─ HELLO name=Alice ──→│                      │
   │←──── WELCOME ────────┤                      │
   │                      │                      │
   ├─ CREATE_ROOM ────────→│                      │
   │←─ ROOM_CREATED ──────┤                      │
   │←─ JOINED ────────────┤                      │
   │                      │                      │
   │                      │←─ HELLO name=Bob ───┤
   │                      ├──── WELCOME ────────→│
   │                      │                      │
   │                      │←─ JOIN roomId=R1 ───┤
   │← PLAYER_JOINED ──────┤──── JOINED ─────────→│
   │                      │                      │
   ├─ START roomId=R1 ───→│                      │
   │← START_ACKNOWLEDGED ─┤                      │
   │                      │                      │
   │                      │←─ START roomId=R1 ──┤
   │← GAME_STARTED ───────┼──── GAME_STARTED ───→│
   │  (手札配布)           │   (手札配布)          │
```

#### ケース 2: カードプレイ

```
Client A                Server                Client B, C, D
   │                      │                      │
   ├─ PLAY move=8S ──────→│                      │
   │                      │ [合法性チェック]     │
   │                      │ [手札更新]          │
   │                      │ [特殊効果評価]       │
   │                      │                      │
   │← MOVE_PLAYED ────────┼─ MOVE_PLAYED ───────→│
   │  by=A move=8S        │  by=A move=8S        │
   │                      │                      │
   │← SPECIAL_EFFECT ─────┼─ SPECIAL_EFFECT ────→│
   │  effect=EIGHT_CUT    │  effect=EIGHT_CUT    │
   │                      │                      │
   │← FIELD_CLEARED ──────┼─ FIELD_CLEARED ──────→│
```

#### ケース 3: 再接続

```
Client                  Server
   │                      │
   ├─ HELLO ─────────────→│
   │  resumeToken=xxx     │ [トークン検証]
   │                      │ [セッション復元]
   │←───── WELCOME ───────┤
   │  playerId=p1         │
   │  resumeToken=xxx     │
   │                      │
   │← STATE_SYNC ─────────┤ [完全な状態送信]
   │  (現在の手札・盤面)   │
```

---

## 🛠️ 開発ガイド

### コードの理解

#### 重要なクラスとその役割

| クラス                 | 場所                                             | 役割                                             |
| ---------------------- | ------------------------------------------------ | ------------------------------------------------ |
| `DaihinminApplication` | `server/src/main/java/com/tus/daihinmin/`        | Spring Boot アプリケーションのエントリーポイント |
| `GameWebSocketHandler` | `server/src/main/java/com/tus/daihinmin/ws/`     | WebSocket メッセージの受信・処理・送信           |
| `SessionManager`       | `server/src/main/java/com/tus/daihinmin/ws/`     | プレイヤーセッション管理・再接続処理             |
| `WebSocketConfig`      | `server/src/main/java/com/tus/daihinmin/ws/`     | WebSocket エンドポイント設定                     |
| `RoomManager`          | `server/src/main/java/com/tus/daihinmin/engine/` | ゲームルームの作成・管理                         |
| `GameEngine`           | `server/src/main/java/com/tus/daihinmin/engine/` | ゲームロジック・状態管理                         |
| `Card`                 | `server/src/main/java/com/tus/daihinmin/engine/` | トランプカードの表現                             |
| `Move`                 | `server/src/main/java/com/tus/daihinmin/engine/` | プレイヤーの手の表現                             |
| `AutoPlayAgent`        | `server/src/main/java/com/tus/daihinmin/engine/` | AI 自動プレイ                                    |
| `RuleEngine`           | `server/src/main/java/com/tus/daihinmin/rules/`  | カスタムルール DSL 評価                          |

### 機能追加の手順

#### 例: 新しい特殊ルール「11 バック」を追加

1. **GameContext に状態フラグを追加**

   ```java
   // GameEngine.java の GameContext クラス
   private boolean elevenBackActive = false;
   ```

2. **Move クラスで判定ロジックを追加**

   ```java
   // Move.java
   public boolean containsEleven() {
       return cards.stream().anyMatch(c -> c.getRank() == Rank.JACK);
   }
   ```

3. **GameEngine で効果を評価**

   ```java
   // GameEngine.java の applyMove() メソッド内
   if (move.containsEleven()) {
       context.setElevenBackActive(!context.isElevenBackActive());
       result.setElevenBackTriggered(true);
   }
   ```

4. **クライアントに通知**

   ```java
   // GameWebSocketHandler.java の handlePlay() メソッド内
   if (result.isElevenBackTriggered()) {
       broadcastToRoom(roomId,
           String.format("type=SPECIAL_EFFECT effect=ELEVEN_BACK active=%s",
               gameContext.isElevenBackActive()), null);
   }
   ```

5. **UI に反映**
   ```javascript
   // client/index.html の handleMessage() 関数内
   case "SPECIAL_EFFECT":
       if (params.effect === "ELEVEN_BACK") {
           gameStatus.elevenBack = params.active === "true";
           log("11バック効果が発動！", "special-effect");
       }
       break;
   ```

### デバッグ方法

#### 1. **ログレベルの調整**

`server/src/main/resources/application.yml` を編集：

```yaml
logging:
  level:
    com.tus.daihinmin: DEBUG # TRACE にすると更に詳細
    org.springframework.web.socket: DEBUG
```

#### 2. **IDE でのデバッグ**

**IntelliJ IDEA / Eclipse:**

- `DaihinminApplication.java` を右クリック
- 「Debug 'DaihinminApplication'」を選択
- ブレークポイントを設定して動作確認

#### 3. **curl でのテスト**

WebSocket テスト用のツールを使用：

```bash
# websocat のインストール（macOS）
brew install websocat

# WebSocketに接続
websocat ws://localhost:8080/ws

# メッセージ送信（接続後に入力）
type=HELLO name=TestPlayer
```

#### 4. **ログファイルの確認**

Docker 環境の場合：

```bash
# リアルタイムでログ表示
docker-compose logs -f server

# 特定の文字列で検索
docker-compose logs server | grep "ERROR"

# 最新100行のみ表示
docker-compose logs --tail=100 server
```

### テストの追加

#### 単体テストの例

```java
// server/src/test/java/com/tus/daihinmin/engine/GameEngineTest.java
package com.tus.daihinmin.engine;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {

    @Test
    void testIsLegalMove_SingleCard() {
        GameEngine engine = new GameEngine();
        GameEngine.GameContext context = new GameEngine.GameContext("testRoom");

        // テストデータのセットアップ
        List<Card> hand = Arrays.asList(
            new Card(Card.Suit.SPADES, Card.Rank.EIGHT)
        );
        context.getPlayerHands().put("player1", hand);
        context.setCurrentPlayerId("player1");

        // 合法手のテスト
        boolean result = engine.isLegalMove("SINGLE:8S", context);
        assertTrue(result, "SINGLE:8S should be legal");
    }

    @Test
    void testIsLegalMove_Revolution() {
        GameEngine engine = new GameEngine();
        GameEngine.GameContext context = new GameEngine.GameContext("testRoom");

        // 4枚出し（革命）のテスト
        List<Card> hand = Arrays.asList(
            new Card(Card.Suit.SPADES, Card.Rank.EIGHT),
            new Card(Card.Suit.HEARTS, Card.Rank.EIGHT),
            new Card(Card.Suit.DIAMONDS, Card.Rank.EIGHT),
            new Card(Card.Suit.CLUBS, Card.Rank.EIGHT)
        );
        context.getPlayerHands().put("player1", hand);
        context.setCurrentPlayerId("player1");

        boolean result = engine.isLegalMove("QUADRUPLE:8S,8H,8D,8C", context);
        assertTrue(result, "Quadruple should trigger revolution");
    }
}
```

#### テストの実行

```bash
cd server

# 全テスト実行
./gradlew test

# 特定のテストのみ実行
./gradlew test --tests GameEngineTest

# テストレポート生成
./gradlew test
# レポート: build/reports/tests/test/index.html
```

### 設定ファイルの説明

#### `application.yml`

```yaml
server:
  port: 8080 # サーバーポート

spring:
  application:
    name: daihinmin-server # アプリケーション名

game:
  max-tables: 3 # 最大テーブル数
  max-players-per-table: 4 # テーブルごとの最大プレイヤー数
  heartbeat-interval: 15000 # ハートビート間隔（ミリ秒）
  session-timeout: 300000 # セッションタイムアウト（5分）

logging:
  level:
    com.tus.daihinmin: DEBUG # ログレベル
```

#### `build.gradle.kts`

```kotlin
plugins {
    java                           # Java プロジェクト
    id("org.springframework.boot") version "3.2.0"
    id("io.spring.dependency-management") version "1.1.4"
}

java {
    sourceCompatibility = JavaVersion.VERSION_21  # Java 21 使用
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    // Spring Boot 依存関係
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    // ... その他
}
```

---

## 🐛 トラブルシューティング

### よくある問題と解決方法

#### 1. **Docker 起動時にポートエラー**

```
Error: bind: address already in use
```

**原因**: ポート 8080 または 3000 が既に使用されている

**解決方法**:

```bash
# 使用中のポートを確認
lsof -i :8080
lsof -i :3000

# プロセスを停止
kill -9 <PID>

# または、docker-compose.yml のポート番号を変更
ports:
  - "8081:8080"  # 8080 → 8081 に変更
```

---

#### 2. **WebSocket 接続が失敗する**

```
WebSocket connection failed
```

**原因**:

- サーバーが起動していない
- URL が間違っている
- CORS の問題

**解決方法**:

```bash
# サーバー起動確認
docker-compose ps
# または
curl http://localhost:8080/actuator/health

# ログ確認
docker-compose logs server

# CORS設定確認（WebSocketConfig.java）
.setAllowedOrigins("*")  # 開発環境のみ
```

---

#### 3. **手札が表示されない**

**原因**: ゲームが開始していない、または接続が切れている

**解決方法**:

1. ブラウザのコンソールを開く（F12）
2. エラーメッセージを確認
3. WebSocket 接続状態を確認
4. 再接続を試す

---

#### 4. **カードが出せない（ILLEGAL_MOVE エラー）**

**原因**:

- 手番ではない
- 場のカードより弱い
- カードの形式が間違っている

**解決方法**:

1. 現在の手番プレイヤーを確認
2. 場に出ているカードを確認
3. カード表記が正しいか確認（例: `8S`, `8S,8D`）

---

#### 5. **Gradle ビルドエラー**

```
Could not find or load main class
```

**解決方法**:

```bash
cd server

# Gradleキャッシュをクリア
./gradlew clean

# 再ビルド
./gradlew build

# または
./gradlew bootRun --refresh-dependencies
```

---

#### 6. **Docker イメージのビルドが遅い**

**原因**: 依存関係のダウンロードに時間がかかる

**解決方法**:

```bash
# BuildKitを有効化（Docker 18.09+）
export DOCKER_BUILDKIT=1

# ビルド
docker-compose build --parallel
```

---

## 📚 参考資料

### 公式ドキュメント

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Spring WebSocket](https://docs.spring.io/spring-framework/reference/web/websocket.html)
- [Docker Documentation](https://docs.docker.com/)
- [Gradle User Manual](https://docs.gradle.org/)

### プロジェクト内ドキュメント

- [`project-requirements-document.md`](project-requirements-document.md) - 詳細な要件定義書
- [`DOCKER_GUIDE.md`](DOCKER_GUIDE.md) - Docker の詳細ガイド

### 学習リソース

- [Java 21 Features](https://openjdk.org/projects/jdk/21/)
- [WebSocket Protocol (RFC 6455)](https://datatracker.ietf.org/doc/html/rfc6455)
- [大富豪のルール](https://ja.wikipedia.org/wiki/%E5%A4%A7%E5%AF%8C%E8%B1%AA)

---

## 🤝 コントリビューション

このプロジェクトは学習目的のプロジェクトです。

### 貢献方法

1. このリポジトリをフォーク
2. 機能ブランチを作成 (`git checkout -b feature/amazing-feature`)
3. 変更をコミット (`git commit -m 'Add amazing feature'`)
4. ブランチをプッシュ (`git push origin feature/amazing-feature`)
5. プルリクエストを作成

---

## 📄 ライセンス

このプロジェクトは学習目的で作成されています。

---

## 👥 作成者

TUS（東京理科大学）- 2025 年度 2 学期プロジェクト

---

## 📝 更新履歴

### v0.0.1-SNAPSHOT (2025-10-16)

- ✅ 初期リリース
- ✅ 基本的な大富豪ゲームロジック実装
- ✅ WebSocket 通信実装
- ✅ 革命・8 切り・J バックルール実装
- ✅ 自動プレイ機能実装
- ✅ Docker 対応
- ✅ 再接続機能実装

---

<div align="center">

**🎴 大富豪アプリケーション**

[🔝 トップに戻る](#-大富豪アプリケーション)

Made with ❤️ by TUS Team

</div>
````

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
