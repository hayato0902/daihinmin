# 大富豪 (Daihinmin) Online Suite

リアルタイム WebSocket 通信とカスタムルールエンジンを備えた大富豪アプリケーションです。サーバーは Spring Boot 3 + Java 21、クライアントは nginx で配信される静的 HTML/JS で構成され、Docker で一括デプロイできます。サーバー・クライアント間の通信はすべて **JSON 形式** で行われ、旧 PRD で記載されていた `KEY=VALUE` 形式は使用していません。

---

## 目次

1. [概要と特徴](#概要と特徴)
2. [クイックスタート](#クイックスタート)
3. [リポジトリ構成](#リポジトリ構成)
4. [全体アーキテクチャ](#全体アーキテクチャ)
5. [ゲーム体験の流れ](#ゲーム体験の流れ)
6. [サーバー内部構造](#サーバー内部構造)
7. [クライアントアプリ](#クライアントアプリ)
8. [APIとプロトコル](#apiとプロトコル)
9. [デプロイと運用](#デプロイと運用)
10. [テストとログ](#テストとログ)
11. [設計判断と理由](#設計判断と理由)
12. [追加ドキュメント](#追加ドキュメント)

---

## 概要と特徴

- **リアルタイム対戦**: Spring WebSocket (`/ws`) 上で状態同期。1 プレイヤー 1 セッションを `SessionManager` が追跡し、切断後も resumeToken で復帰できます。
- **柔軟なルールシステム**: `rules` パッケージの Condition × Effect モデルで 8 切り・革命・J バック・5 飛び・7 渡しなどを JSON で組み立て可能。REST API からその場で登録できます。
- **サーバーサイド AI**: `AutoPlayAgent` が `ScheduledExecutorService` で CPU プレイヤーを制御し、人間の遅延に影響しない形で MOVE/PASS/7渡しを代理実行します。
- **Docker 化済み**: サーバー/クライアントとも個別 Dockerfile を用意。Compose でリバースプロキシ不要のブリッジネットワークを自動構築します。
- **Chrome フレンドリー UI**: 単一 HTML (`client/index.html`) で接続、部屋作成、七渡し入力、ログ閲覧、ルールセット登録まで完結。`rule-creator.html` はビジュアルなルールエディタです。

---

## クイックスタート

Docker Desktop が動作する環境であれば以下だけで起動できます。

```bash
# ルートディレクトリで実行
docker compose up -d --build
# or Makefile ショートカット
make up
```

- Web クライアント: http://localhost (ポート 80 または 3000)
- Spring Boot サーバー: http://localhost:8080

停止/再起動:

```bash
make down
make restart
```

詳しいコンテナ操作は `DOCKER_GUIDE.md` を参照してください。

---

## リポジトリ構成

```
daihinmin2/
├── README.md
├── DOCKER_GUIDE.md                 # 追加の Docker 操作手順
├── project-requirements-document.md
├── compose.yml                     # client/server 2 コンテナ
├── Makefile                        # docker compose ラッパー
├── client/
│   ├── Dockerfile                  # nginx:alpine ベース
│   ├── index.html                  # メイン UI
│   ├── rule-creator.html           # ルール作成 UI
│   └── nginx.conf
├── server/
│   ├── Dockerfile (Gradle マルチステージ)
│   ├── build.gradle.kts, settings.gradle.kts
│   ├── docs/                       # 実装ノート (7 渡し等)
│   └── src/main/java/com/tus/daihinmin/
│       ├── controller/RuleController.java
│       ├── dto/ (GameStateMessage 等)
│       ├── engine/ (GameEngine, AutoPlayAgent, RoomManager)
│       ├── rules/ (RuleEngine, parser, conditions/effects)
│       ├── service/RuleService.java
│       └── ws/ (WebSocketConfig, GameWebSocketHandler 他)
├── specs/                          # 仕様補足 (空でもディレクトリ確保)
└── test-reports/                   # Gradle テスト結果出力先
```

---

## 全体アーキテクチャ

| レイヤ | 役割 | 主な実装 |
| --- | --- | --- |
| クライアント (nginx + HTML/JS) | WebSocket/REST クライアント。UI レンダリング・ルール投稿・ログ表示を担当 | `client/index.html`, `client/rule-creator.html` |
| リアルタイム通信層 | WebSocket `/ws` エンドポイント。平文 JSON メッセージを受信し `GameWebSocketHandler` が処理 | `ws/GameWebSocketHandler`, `ws/WebSocketConfig` |
| ルーム・プレイヤー管理 | セッション復元、プレイヤー⇔セッション紐付け、ルーム作成/参加/開始権限 | `ws/SessionManager`, `ws/support/PlayerConnectionRegistry`, `engine/RoomManager` |
| ゲームロジック | デッキ生成、手番処理、Move 検証、特殊ルール (8 切り・革命・J バック・5 飛び・9 リバース・7 渡し) | `engine/GameEngine`, `engine/Card`, `engine/Move`, `engine/AutoPlayAgent` |
| ルールエンジン | Condition/Effect を JSON から復元。RuleTiming (ON_CARD_PLAYED/AFTER_CARD_PLAYED etc.) ごとに評価 | `rules/RuleEngine`, `rules/parser/RuleParser` |
| ルール API | ルールセット登録/取得/削除/キャッシュ削除 | `controller/RuleController`, `service/RuleService` |
| データ転送 | DTO 化と JSON 直列化 | `dto/MessageDto`, `dto/GameStateMessage`, `ws/support/GameMessagingService` |

データは RDB に永続化せず、1 ゲームあたり `GameStateStore` (ConcurrentMap) に保持されます。軽量・低遅延が目的のため、サーバー再起動でセッションは消えます。

---

## ゲーム体験の流れ

1. **HELLO**: クライアントが WebSocket を開き、`{"type":"HELLO","name":"Alice","resumeToken":null}` を送信。`SessionManager` がプレイヤー ID と resumeToken を払い出し `WELCOME` JSON を返します。
2. **ルーム作成/参加**:  
   - `CREATE_ROOM` で部屋 ID・座席数・ルールセット ID (または JSON) を送信。作成者はホスト指定で自動参加。  
   - 既存部屋は `JOIN`、存在チェックを兼ねる場合は `JOIN_OR_CREATE`。
3. **ルールセット準備**: UI から `POST /api/rules` に JSON を投げるか、`rule-creator.html` で GUI 操作→HTTP POST します。`RuleService` が `RuleParser` を使い DTO → `RuleSet` に変換・キャッシュ。
4. **ゲーム開始**: ホストが `START` を送ると、`GameEngine.initializeGame` がジョーカー枚数を含めてデッキを構築。ダイヤ 3 所持者が先手となり、`GAME_STARTED` メッセージで各プレイヤーの手札・座席・ルール情報を送信。
5. **プレイ進行**:  
   - `PLAY` で `SINGLE:3D` など専用フォーマットを送信 (`Move.fromString` が解析)。合法なら `GameEngine.applyMove` が状態更新し、`GameStateMessage` を全プレイヤーに配布。  
   - `PASS`、`AUTO_PLAY_TOGGLE`、`SEVEN_PASS_SELECT` も同様に JSON で処理。7 渡し中は遊技をブロックし `GameContext.isAwaitingSevenPassSelection()` を見て UI がカード選択を促します。
6. **自動プレイ**: プレイヤーが auto-play を ON にすると `AutoPlayAgent` が 1 秒後に `findBestMove` を呼び、必要なら `handleAutoPlay/handleAutoPass/handleAutoSevenPass` が自動送信。
7. **終了とランキング**: `GameContext` が順位を確定すると `GameStateMessage.finalRankings` で結果を送信。全員上がったら `gameFinished=true`。ホストが新しいゲームを始めるか、`make restart` 等でクリーンアップします。

---

## サーバー内部構造

### 1. セッション・接続管理

- `SessionManager`: resumeToken ↔ プレイヤー情報を保持。`HELLO` 時に新規作成、`resumeToken` で復帰。ハートビート (`HEARTBEAT` → `PONG`) を受信するとタイムスタンプ更新。
- `PlayerConnectionRegistry`: WebSocket セッション ID とプレイヤー ID を双方向にマッピングし、全クライアントへのブロードキャストで利用。
- `GameStateStore`: ルーム ID → `GameEngine.GameContext` を保持する ConcurrentMap。`startGame` で作成した状態をゲーム終了まで保持し、必要に応じて `remove(roomId)` でクリーンアップします。
- `GameMessagingService`: Jackson で DTO をシリアライズし、特定プレイヤー or ルーム全体に送信。`GameStateBuilder` を使ってプレイヤーごとに手札・イベントを加工します。

### 2. ルームとライフサイクル

`RoomManager` は In-Memory で部屋を管理。ホストが `PlayerType.HOST` として格納され、スタート権限・ルール変更権限を持ちます。`RoomManager.GameRoom` は `rule` (旧ブールフラグ) と `ruleSet` (JSON ベース) の両方を保持し、後方互換性を確保しています。

### 3. GameEngine と特殊ルール

`GameEngine` の主な役割:

- **初期化**: 指定ジョーカー枚数 (RuleSet.jokerCount) を含む標準 52 枚 + ジョーカーのデッキを作成。標準 52 枚をプレイヤーに順番に配り、余りがあれば先頭から 1 枚ずつ追加し、最後にジョーカーをランダムに配布。手札は rank 降順ソート。
- **Move 解析**: `Move.fromString` が `SINGLE/PAIR/TRIPLE/QUADRUPLE/SEQUENCE` を判定し、ジョーカーをワイルドカードとして扱います。スペード 3 返し (ジョーカーへのカウンター) もここで検証。
- **合法手チェック**: 自身の手札保持確認→場との比較 (`isStrongerThan` が革命/J バック状態を考慮)→条件に通れば採用。
- **状態管理**: `GameContext` が `revolutionActive`, `jBackActive`, `reverseActive`, `sequenceActive`, `pendingSevenPass`, `playedCardHistory` 等を持ち、`GameStateMessage` に渡されます。
- **7 渡し統合**: `RuleContext` の動的データ (`give_hand_*`) を読み取り、`PendingSevenPass` を生成。選択完了まで次のアクションをブロックし、AutoPlay なら `resolvePendingSevenPassAutomatically` でカードを自動選択します。
- **ターン制御**: `advanceTurn` は reverse 状態を見て時計/反時計回りを切替。skipCount があれば該当プレイヤーを自動パスにします。

### 4. ルールエンジンと RuleService

- `RuleService` は `RuleParser` を注入し、`ConcurrentHashMap` にルールセットをキャッシュ。サーバー起動時に `default`, `beginner_mode`, `advanced_rules` をロードし、`/api/rules/cache/clear` で再構築できます。
- `RuleParser` は `RuleSetDto` を `RuleSet` へ変換。`ConditionFactory` と `EffectFactory` が JSON をクラスインスタンスへ復元します。
- `RuleEngine` は `RuleTiming` 別にルールをフィルタし適用。Condition が true の場合に Effect を順に実行し、フラグ (`shouldClearField`, `shouldSkipNextPlayer` etc.) を `RuleContext` に書き込みます。
- Condition/Effect 例:  
  - `CardContainsRankCondition(8)` + `ClearFieldEffect` → 8 切り  
  - `CardCountCondition >= 4` + `RevolutionEffect` → 革命  
  - `CardContainsRankCondition(7)` + `GiveHandEffect.forRank(7)` → 7 渡し  
  - `SkipNextPlayerEffect` は rank ごとにスキップ人数を求め、`RuleContext.setSkipCount` に書き込みます。

### 5. DTO とイベント

- `MessageDto` ファミリー: `WELCOME`, `ROOM_CREATED`, `JOINED`, `GAME_STARTED`, `ERROR`, `AUTO_PLAY_ENABLED/DISABLED`, `RULESET_UPDATED`, `PLAYER_LEFT` 等の通知を定義。
- `GameStateMessage`: 1 プレイヤー視点の状態 (`myHand`, `field`, `fieldHistory`, `players`, `gameStatus`, `events`, `sevenPass`, `finalRankings`). `GameStateBuilder` が `GameContext` → DTO へ変換し、CPU プレイヤー情報なども含めます。

---

## クライアントアプリ

### index.html (メイン UI)

- 純粋な HTML/CSS/ES6 で構成。Webpack 等は使わないため、nginx からそのまま配信します。
- 機能ハイライト:
  - 接続フォーム (名前、ルーム ID、座席数、ルールセット選択)
  - ルールセット初期化ボタン (`setupDefaultRules`) が `POST http://<host>:8080/api/rules` で default/beginner/advanced を再登録。
  - 手札 UI はカード型コンポーネントで実装。選択すると `PLAY` で `SINGLE:3H,3S` 形式へ変換。
  - 場の履歴 (`fieldHistory`) や順位表、イベントログ (革命/8 切り/スキップ 等) をリアルタイム表示。
  - 7 渡し UI (`renderSevenPassPrompt`) が `SEVEN_PASS_SELECT` を送信。
  - AutoPlay ボタンが `AUTO_PLAY_TOGGLE` を送信し、状態に応じて色を切り替え。

### rule-creator.html (ルールエディタ)

- プリセットテンプレート (デフォルト/初心者/上級) を選んで Enabled/Disabled を GUI 操作。各ルールの condition/effect/priority を編集できます。
- 「サーバーに登録」ボタンで `/api/rules` に POST。レスポンスを画面上に表示。

### nginx 設定

- `client/Dockerfile` は `nginx:alpine` ベースで HTML と `nginx.conf` をコピーするだけの軽量構成。
- `nginx.conf` は SPA 風挙動 (`try_files $uri $uri/ /index.html`) を採用。静的アセットには長期キャッシュヘッダを設定しています。

---

## APIとプロトコル

全ての通信は JSON を前提にしており、REST API も WebSocket も `Content-Type: application/json` でメッセージをやり取りします。旧 PRD に記載されていた `KEY=VALUE` フォーマットは現在のコードでは一切使用していません。

### REST API (JSON)

Spring MVC で公開している REST API はルールセット管理のためのものです。`RuleController` が `RuleSetDto` を `@RequestBody` として受け取り、`RuleService`/`RuleParser` が Java オブジェクトへと変換します。

| メソッド/パス | 例 | 説明 |
| --- | --- | --- |
| `GET /api/rules/default` | `curl http://localhost:8080/api/rules/default` | 組み込みデフォルトルールの概要を返す |
| `POST /api/rules` | `curl -X POST -H "Content-Type: application/json" -d @custom.json http://localhost:8080/api/rules` | JSON で投稿されたルールセットを `RuleSet` として登録 |
| `GET /api/rules/{id}` | `.../api/rules/advanced_rules` | ルールセットのメタ情報 (名前/説明/ルール数/有効ルール数) |
| `HEAD /api/rules/{id}` |  | 存在確認 (HTTP 200/404) |
| `DELETE /api/rules/{id}` |  | カスタムルール削除 (default/beginner/advanced は保護) |
| `GET /api/rules` |  | 登録済み ID 一覧 |
| `POST /api/rules/cache/clear` |  | キャッシュを初期化し、組み込み 3 種を再登録 |

投稿する JSON (例: 初心者モード):

```json
{
  "id": "beginner_mode",
  "name": "初心者モード",
  "description": "8切りのみ",
  "jokerCount": 0,
  "rules": [
    {
      "id": "eight_cut",
      "name": "8切り",
      "timing": "AFTER_CARD_PLAYED",
      "condition": { "type": "CARD_CONTAINS_RANK", "rank": 8 },
      "effects": [{ "type": "CLEAR_FIELD" }],
      "priority": 100,
      "enabled": true
    }
  ]
}
```

### WebSocket プロトコル (JSON 専用)

`/ws` エンドポイントでは、クライアント・サーバー双方が JSON で `type` フィールドを持つメッセージをやり取りします。`GameWebSocketHandler` が Jackson を用いて `Map<String,String>` に変換し、`GameMessagingService` は `MessageDto` / `GameStateMessage` を JSON にシリアライズして送信します。

#### メッセージ共通仕様

- **送信形式**: `{"type":"<MESSAGE_TYPE>", ...}`  
  ヘッダや区切り文字を使わず、1 メッセージ = 1 JSON 文字列。
- **応答形式**: `MessageDto` (歓迎/通知/エラー) または `GameStateMessage` (ゲーム状態)。
- **セッション紐付け**: `HELLO` 成功後に `resumeToken` を受け取り、以降のメッセージで再接続できます。
- **エラー通知**: 例 `{"type":"ERROR","code":"ROOM_NOT_FOUND","message":"Room does not exist"}`。

#### 代表的なメッセージ例

| 種別 | 送信内容 (例) | サーバー応答 |
| --- | --- | --- |
| `HELLO` | `{"type":"HELLO","name":"Alice","resumeToken":null}` | `WELCOME` (playerId/resumeToken) |
| `CREATE_ROOM` | `{"type":"CREATE_ROOM","roomId":"ROOM1","seats":4,"name":"Alice","ruleSetId":"default"}` | `ROOM_CREATED`, 続いて `JOINED` |
| `JOIN` | `{"type":"JOIN","roomId":"ROOM1","name":"Bob"}` | `JOINED` + 既存プレイヤーへ通知 |
| `START` | `{"type":"START","roomId":"ROOM1"}` (ホストのみ) | `GAME_STARTED` (手札、プレイヤー一覧、適用ルール) |
| `PLAY` | `{"type":"PLAY","roomId":"ROOM1","move":"PAIR:3H,3S"}` | `GAME_STATE` |
| `PASS` | `{"type":"PASS","roomId":"ROOM1"}` | `GAME_STATE` |
| `SEVEN_PASS_SELECT` | `{"type":"SEVEN_PASS_SELECT","roomId":"ROOM1","cards":"3H,4C"}` | `GAME_STATE` |
| `AUTO_PLAY_TOGGLE` | `{"type":"AUTO_PLAY_TOGGLE","enable":true}` | `AUTO_PLAY_ENABLED` |
| `UPDATE_RULESET` | `{"type":"UPDATE_RULESET","ruleSetId":"advanced_rules"}` | `RULESET_UPDATED` |
| `HEARTBEAT` | `{"type":"HEARTBEAT"}` | `{ "type":"PONG" }` |

`GAME_STATE` メッセージ例 (短縮):

```json
{
  "type": "GAME_STATE",
  "timestamp": 1736200000000,
  "myHand": ["3D","4D","5H"],
  "field": { "cards": ["5C","5S"], "playerId": "p2", "playerName": "Bob" },
  "gameStatus": { "revolution": false, "jback": true, "reverse": false, "sequence": false },
  "players": [
    { "id": "p1", "name": "Alice", "cardCount": 5, "isCurrentTurn": true },
    { "id": "p2", "name": "Bob", "cardCount": 3, "lastAction": "PLAYED" }
  ],
  "events": [{ "type": "JBACK", "message": "11バック発動！", "playerId": "p2" }],
  "sevenPass": null,
  "gameFinished": false
}
```

このメッセージは各プレイヤーごとに `myHand` と `isCurrentTurn` などが異なります。`GameStateBuilder` が `GameContext` をもとにプレイヤー視点へ変換し、`GameMessagingService.broadcastGameState` が順次送信します。

---

---

## RuleSet JSON → Java オブジェクト化の流れ

1. **クライアント送信**  
   ルールエディタや `setupDefaultRules()` が `POST /api/rules` に JSON を送ります。この JSON は `RuleSetDto` (`id`, `name`, `description`, `jokerCount`, `rules[]` など) の形と一致させます。

2. **コントローラ層**  
   `RuleController.registerRuleSet()` で `@Valid @RequestBody RuleSetDto` として受け取り、バリデーションを通過した DTO を `RuleService` へ渡します。

3. **サービス層**  
   `RuleService.registerRuleSet()` が `RuleParser.parseRuleSetFromDto(dto)` を呼び、組み立てられた `RuleSet` (Java オブジェクト) をキャッシュ (`ConcurrentHashMap`) に保存します。ここで ID 衝突や JSON 不備があれば `IllegalArgumentException` を投げ、HTTP 400 を返します。

4. **RuleParser の役割**  
   - `RuleSetDto` に含まれる `RuleDto` を 1 つずつ処理し、`ConditionFactory` と `EffectFactory` を使って JSON 定義を Java 実装 (`CardContainsRankCondition`, `ClearFieldEffect` など) に変換します。  
   - `RuleTiming.fromCode()` で実行タイミングを列挙型へ変換し、`Rule.Builder` に priority/enabled などをセットします。  
   - DTO に `jokerCount` があれば `RuleSet` に記録し、`GameEngine` がカード配布時にジョーカー枚数を調整します。

5. **利用**  
   - ルーム作成時 (`CREATE_ROOM`) に `ruleSetId` もしくは `ruleSetJson` を指定すると、`RuleService` 経由で `RuleSet` が取得され `RoomManager` に渡されます。  
   - ゲーム開始時 (`startGame`) に `GameContext.setRuleSet()` へセットされ、`RuleEngine` が `RuleTiming` ごとに Condition/Effect を実行します。

この流れにより、ユーザーが投稿した JSON ルールセットは型安全な Java オブジェクトとして評価・実行されます。

---

## デプロイと運用

### Docker イメージ

| サービス | ベース | 特徴 |
| --- | --- | --- |
| `server/Dockerfile` | `gradle:8.5-jdk21` → `eclipse-temurin:21-jre-alpine` | マルチステージで `bootJar` をビルド。`SPRING_PROFILES_ACTIVE=production`、`JAVA_OPTS` を環境変数で注入。Actuator ヘルスチェック (`/actuator/health`) で監視。 |
| `client/Dockerfile` | `nginx:alpine` | HTML をコピーして 80 番待受け。 |

`compose.yml` は `daihinmin-network` (bridge) 上で server(8080) と client(80/3000) を連携させます。`depends_on`/`healthcheck` によりサーバーが起動してからクライアントを公開します。

### ローカル開発 (Docker なし)

```bash
# サーバー
cd server
./gradlew bootRun

# クライアント (任意の静的サーバー)
cd client
python -m http.server 3000
# ブラウザから http://localhost:3000 を開き、WebSocket URL を ws://localhost:8080/ws に設定
```

### ログと設定

- ログ: `SLF4J + Logback` が標準出力に INFO/DEBUG を出します。AutoPlay や特殊ルール発動時のログが GameEngine/AutoPlayAgent から出力されます。
- 設定: `server/src/main/resources/application.yml` に Spring 設定 (WebSocket, Actuator 等) を記述。
- `JAVA_OPTS` でヒープサイズなどを Compose から調整可能。

---

## テストとログ

- `./server/gradlew test` で `server/src/test/java` の単体/統合テスト (例: 7 渡しルールの統合テスト) を実行します。結果は `test-reports/` に保存されます。
- 7 渡し実装に関する詳細とテストケースは `server/docs/IMPLEMENTATION_SUMMARY.md` と `server/docs/SEVEN_PASS_RULE_IMPLEMENTATION.md` を参照してください。
- AutoPlay や RuleEngine の挙動は INFO ログで追跡できるため、`docker compose logs -f server` でリアルタイム監視するのが簡単です。

---

## 設計判断と理由

- **Spring Boot + Java 21**: WebSocket (`TextWebSocketHandler`)・REST (`@RestController`)・バリデーション (Jakarta Validation)・Actuator ヘルスチェックを 1 つのフレームワークで統一でき、JDK21 の Virtual Thread 互換性も担保できるため採用しています。
- **Jackson JSON シリアライゼーション**: ルールセット (Condition/Effect) やゲーム状態を人間可読な JSON でやり取りでき、クライアントからの POST をそのまま DTO にバインドできるため。`RuleParser` の柔軟性が高まります。
- **ルールエンジン (Condition × Effect)**: ルールごとの優先度・有効/無効状態を JSON だけで定義でき、`rule-creator.html` や外部ツールから変更可能にするため。7 渡しのような複雑な挙動も `RuleContext` の動的データで再利用できます。
- **AutoPlay をサーバー側に実装**: クライアントに AI ロジックを置かず、遅延やチートに影響されない形で CPU 行動を決定するため。`ScheduledExecutorService` で遅延実行し、通常の `PLAY/PASS` ルーチンを再利用します。
- **Docker マルチステージ**: ビルドと実行環境を分離し、本番向けイメージのサイズ削減・ビルドキャッシュの効率化を図るため。サーバー側では Actuator をヘルスチェックに利用し、orchestrator からの監視を簡易化。
- **nginx + 静的 HTML**: 要件上 Chrome 向けの軽量 UI が必要であり、高度なビルドステップ無しでも即座に配布できる。nginx を採用することでブラウザキャッシュ制御も簡単になります。
- **レガシー `GameRule` 継続**: 旧クライアントとの互換性確保のため、単純な ON/OFF ルールを維持しつつ、新しい `RuleSet` へ移行しやすい設計にしています。

---

## 追加ドキュメント

- `project-requirements-document.md`: 元 PRD。機能要件・通信仕様の歴史を確認できます。
- `DOCKER_GUIDE.md`: 各種 docker compose コマンドやデバッグ時の Tips。
- `server/docs/IMPLEMENTATION_SUMMARY.md`: 7 渡しリファクタ概要。
- `server/docs/SEVEN_PASS_RULE_IMPLEMENTATION.md`: Condition/Effect の例と応用。

開発を進める際は、これらと本 README を併せて参照してください。質問や改善案があれば issue/PR 等で共有をお願いします。
