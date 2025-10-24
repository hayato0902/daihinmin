/**
 * messageHandler.js
 * WebSocketメッセージの解析と処理を担当するモジュール
 */

import * as gameState from './gameState.js';
import { log, logError, logConnected, logGameMessage } from '../utils/logger.js';
import { removeMovePrefix } from '../utils/cardParser.js';
import { renderHand } from '../components/HandComponent.js';
import { renderField } from '../components/FieldComponent.js';
import { renderPlayersInfo } from '../components/PlayerInfoComponent.js';
import { renderGameEffects } from '../components/GameEffectsComponent.js';

/**
 * WebSocketメッセージをパース
 * @param {string} message - KEY=VALUE形式のメッセージ
 * @returns {Object} パースされたパラメータオブジェクト
 */
export function parseMessage(message) {
  const params = {};
  
  console.log('parseMessage: 受信メッセージ:', message);
  
  // typeを先に抽出
  const typeMatch = message.match(/type=(\S+)/);
  if (typeMatch) {
    params.type = typeMatch[1];
  }
  
  // rankings=の場合は特別処理（FINAL_RANKINGSメッセージ用）
  const rankingsIndex = message.indexOf('rankings=');
  if (rankingsIndex !== -1) {
    params.rankings = message.substring(rankingsIndex + 'rankings='.length).trim();
    console.log('パースされたrankings:', params.rankings);
  }
  
  // 通常のパラメータ（空白区切り）
  const parts = message.trim().split(/\s+/);
  
  for (const part of parts) {
    const equalIndex = part.indexOf('=');
    if (equalIndex > 0) {
      const key = part.substring(0, equalIndex);
      let value = part.substring(equalIndex + 1);
      
      // rankingsは既に処理済み
      if (key === 'rankings') {
        continue;
      }
      
      // クォートを除去
      if (value.startsWith('"') && value.endsWith('"')) {
        value = value.slice(1, -1);
      }
      params[key] = value;
    }
  }
  
  console.log('parseMessage結果:', params);
  return params;
}

/**
 * WebSocketメッセージを処理
 * @param {string} message - 受信メッセージ
 * @param {Object} callbacks - UIコールバック関数
 */
export function handleMessage(message, callbacks = {}) {
  logGameMessage(message);
  
  const params = parseMessage(message);
  const type = params.type;
  
  switch (type) {
    case 'WELCOME':
      handleWelcome(params, callbacks);
      break;
      
    case 'ROOM_CREATED':
      handleRoomCreated(params, callbacks);
      break;
      
    case 'JOINED':
      handleJoined(params, callbacks);
      break;
      
    case 'GAME_STARTED':
      handleGameStarted(params, callbacks);
      break;
      
    case 'START_REQUESTED':
      log(`${params.playerId} がゲーム開始を要求 (${params.count}/${params.total})`);
      break;
      
    case 'START_ACKNOWLEDGED':
      log(`ゲーム開始要求受理 (${params.count}/${params.total})`);
      break;
      
    case 'MOVE_PLAYED':
      handleMovePlayed(params, callbacks);
      break;
      
    case 'CARDS_REMAINING':
      handleCardsRemaining(params);
      break;
      
    case 'PLAYER_JOINED':
      handlePlayerJoined(params);
      break;
      
    case 'MOVE_ACCEPTED':
      log(`手が受理されました: ${params.by} - ${params.move}`);
      break;
      
    case 'EVENT':
      log(`イベント: ${params.type} - ${params.reason || ''}`);
      break;
      
    case 'ERROR':
      logError(`エラー: ${params.code} - ${params.msg}`);
      break;
      
    case 'PONG':
      log('ハートビート応答受信');
      break;
      
    case 'PLAYER_ACTION':
      handlePlayerAction(params);
      break;
      
    case 'AUTO_PLAY_ENABLED':
      handleAutoPlayEnabled(callbacks);
      break;
      
    case 'AUTO_PLAY_DISABLED':
      handleAutoPlayDisabled(callbacks);
      break;
      
    case 'FIELD_CLEARED':
      handleFieldCleared(callbacks);
      break;
      
    case 'SPECIAL_EFFECT':
      handleSpecialEffect(params, callbacks);
      break;
      
    case 'PLAYER_FINISHED':
      handlePlayerFinished(params);
      break;
      
    case 'GAME_FINISHED':
      handleGameFinished(callbacks);
      break;
      
    case 'FINAL_RANKINGS':
      handleFinalRankings(params, callbacks);
      break;
      
    default:
      console.warn('未知のメッセージタイプ:', type);
  }
}

/**
 * WELCOMEメッセージ処理
 */
function handleWelcome(params, callbacks) {
  gameState.setPlayerId(params.playerId);
  gameState.setResumeToken(params.resumeToken);
  
  log(`プレイヤーID取得: ${params.playerId} (resumeToken: ${params.resumeToken})`);
  
  if (callbacks.onPlayerIdUpdate) {
    callbacks.onPlayerIdUpdate(params.playerId);
  }
}

/**
 * ROOM_CREATEDメッセージ処理
 */
function handleRoomCreated(params, callbacks) {
  gameState.setCurrentRoomId(params.roomId);
  log(`部屋作成: ${params.roomId}`);
  
  if (callbacks.onRoomUpdate) {
    callbacks.onRoomUpdate(params.roomId);
  }
}

/**
 * JOINEDメッセージ処理
 */
function handleJoined(params, callbacks) {
  gameState.setCurrentRoomId(params.roomId);
  log(`部屋参加: ${params.roomId}`);
  
  // 自分が参加した場合
  if (params.playerId === gameState.getPlayerId()) {
    const playerName = params.playerName || params.name || params.playerId;
    gameState.setRoomPlayer(params.playerId, {
      seat: params.seat,
      name: playerName,
    });
  }
  
  if (callbacks.onRoomUpdate) {
    callbacks.onRoomUpdate(params.roomId);
  }
  
  renderPlayersInfo();
}

/**
 * GAME_STARTEDメッセージ処理
 */
function handleGameStarted(params, callbacks) {
  gameState.setGameFinished(false);
  
  if (params.hand) {
    const hand = params.hand.split(',');
    gameState.setMyHand(hand);
    gameState.clearSelection();
    
    // 自分の残りカード数を初期化
    const playerId = gameState.getPlayerId();
    if (playerId) {
      gameState.setPlayerCardsCount(playerId, hand.length);
    }
    
    // プレイヤー名情報を設定
    if (params.currentPlayerName) {
      gameState.setPlayerName(params.currentPlayer, params.currentPlayerName);
      gameState.setCurrentPlayerName(params.currentPlayerName);
    }
    
    // ゲーム状態を初期化
    const status = {};
    if (params.revolution !== undefined) {
      status.revolution = params.revolution === 'true';
    }
    if (params.jback !== undefined) {
      status.jback = params.jback === 'true';
    }
    if (params.sequence !== undefined) {
      status.sequence = params.sequence === 'true';
    }
    gameState.updateGameStatus(status);
    
    // コンポーネントを描画
    renderHand();
    renderField([], 'ゲーム開始！');
    renderPlayersInfo();
    renderGameEffects();
  }
  
  log('ゲーム開始!');
  
  if (callbacks.onGameStarted) {
    callbacks.onGameStarted();
  }
}

/**
 * MOVE_PLAYEDメッセージ処理
 */
function handleMovePlayed(params, callbacks) {
  console.log('MOVE_PLAYEDメッセージ受信:', params);
  
  // ゲーム終了後は盤面更新をスキップ
  if (gameState.isGameFinished()) {
    console.log('ゲーム終了済みのため、MOVE_PLAYEDをスキップ');
    return;
  }
  
  const byName = params.byName || params.by;
  log(`${byName} が ${params.move} をプレイ`);
  
  // 現在のプレイヤー名を更新
  if (params.currentPlayerName) {
    gameState.setCurrentPlayerName(params.currentPlayerName);
  }
  
  // PASSの場合は場のカードを更新しない
  if (params.move !== 'PASS') {
    gameState.setLastMove(params.move, params.by);
    
    // プレフィックスを除去してカードのみ取得
    const cardsOnly = removeMovePrefix(params.move);
    const fieldCards = cardsOnly.split(',');
    renderField(fieldCards, `${byName} のプレイ`);
  } else {
    // PASSの場合は場はそのまま
    const lastMove = gameState.getLastMove();
    if (lastMove.move) {
      const cardsOnly = removeMovePrefix(lastMove.move);
      const fieldCards = cardsOnly.split(',');
      renderField(fieldCards, `${byName} がパス`);
    } else {
      renderField([], `${byName} がパス`);
    }
  }
  
  // プレイヤー名情報を更新
  if (params.byName) {
    gameState.setPlayerName(params.by, params.byName);
  }
  if (params.currentPlayerName) {
    gameState.setPlayerName(params.currentPlayer, params.currentPlayerName);
  }
  
  // ゲーム状態情報を更新
  const status = {};
  if (params.revolution !== undefined) {
    status.revolution = params.revolution === 'true';
  }
  if (params.jback !== undefined) {
    status.jback = params.jback === 'true';
  }
  if (params.sequence !== undefined) {
    status.sequence = params.sequence === 'true';
  }
  
  if (Object.keys(status).length > 0) {
    gameState.updateGameStatus(status);
    console.log('更新後のgameStatus:', JSON.stringify(gameState.getGameStatus()));
  }
  
  // 自分がカードを出した場合は手札を更新
  const playerId = gameState.getPlayerId();
  if (params.by === playerId && params.move !== 'PASS') {
    const cardsOnly = removeMovePrefix(params.move);
    const cards = cardsOnly.split(',');
    gameState.removeCardsFromHand(cards);
    gameState.clearSelection();
    
    // 自分の残りカード数を更新
    gameState.setPlayerCardsCount(playerId, gameState.getMyHand().length);
    renderHand();
  }
  
  // プレイヤー情報を更新
  renderPlayersInfo();
  renderGameEffects();
}

/**
 * CARDS_REMAININGメッセージ処理
 */
function handleCardsRemaining(params) {
  log(`${params.playerId} の残り手札: ${params.count}枚`);
  
  if (params.playerId && params.count !== undefined) {
    gameState.setPlayerCardsCount(params.playerId, parseInt(params.count));
    renderPlayersInfo();
  }
}

/**
 * PLAYER_JOINEDメッセージ処理
 */
function handlePlayerJoined(params) {
  if (params.playerId && params.seat) {
    const playerName = params.playerName || params.name || params.playerId;
    gameState.setRoomPlayer(params.playerId, {
      seat: params.seat,
      name: playerName,
    });
    renderPlayersInfo();
  }
}

/**
 * PLAYER_ACTIONメッセージ処理
 */
function handlePlayerAction(params) {
  if (params.playerId && params.action) {
    gameState.setPlayerAction(params.playerId, {
      name: params.playerName || params.playerId,
      action: params.action,
    });
  }
}

/**
 * AUTO_PLAY_ENABLEDメッセージ処理
 */
function handleAutoPlayEnabled(callbacks) {
  console.log('Received AUTO_PLAY_ENABLED');
  gameState.setAutoPlay(true);
  log('自動プレイが有効になりました');
  
  if (callbacks.onAutoPlayChanged) {
    callbacks.onAutoPlayChanged(true);
  }
}

/**
 * AUTO_PLAY_DISABLEDメッセージ処理
 */
function handleAutoPlayDisabled(callbacks) {
  console.log('Received AUTO_PLAY_DISABLED');
  gameState.setAutoPlay(false);
  log('自動プレイが無効になりました');
  
  if (callbacks.onAutoPlayChanged) {
    callbacks.onAutoPlayChanged(false);
  }
}

/**
 * FIELD_CLEAREDメッセージ処理
 */
function handleFieldCleared(callbacks) {
  // ゲーム終了後は盤面更新をスキップ
  if (gameState.isGameFinished()) {
    console.log('ゲーム終了済みのため、FIELD_CLEAREDをスキップ');
    return;
  }
  
  gameState.clearField();
  log('場が流れました');
  renderField([], '場が流れました');
}

/**
 * SPECIAL_EFFECTメッセージ処理
 */
function handleSpecialEffect(params, callbacks) {
  console.log('特別な効果を受信:', params);
  
  // ゲーム終了後は特殊効果の表示をスキップ
  if (gameState.isGameFinished()) {
    console.log('ゲーム終了済みのため、SPECIAL_EFFECTをスキップ');
    return;
  }
  
  const effect = params.effect;
  const active = params.active === 'true';
  
  const status = {};
  let message = '';
  
  switch (effect) {
    case 'JBACK':
      status.jback = active;
      message = `Jバック効果が${active ? '発動' : '解除'}されました！`;
      break;
      
    case 'EIGHT_CUT':
      message = '8切りが発動しました！';
      break;
      
    case 'REVOLUTION':
      status.revolution = active;
      message = `革命が${active ? '発動' : '解除'}されました！`;
      break;
  }
  
  if (Object.keys(status).length > 0) {
    gameState.updateGameStatus(status);
  }
  
  if (message) {
    log(message, 'special-effect');
  }
  
  renderGameEffects();
}

/**
 * PLAYER_FINISHEDメッセージ処理
 */
function handlePlayerFinished(params) {
  console.log('プレイヤー終了を受信:', params);
  
  const finishedPlayerName = params.playerName || params.playerId;
  log(`${finishedPlayerName} が ${params.rank}位でゴールしました！`, 'player-finished');
}

/**
 * GAME_FINISHEDメッセージ処理
 */
function handleGameFinished(callbacks) {
  console.log('ゲーム終了を受信');
  log('ゲーム終了！', 'game-finished');
  
  gameState.setGameFinished(true);
  
  if (callbacks.onGameFinished) {
    callbacks.onGameFinished();
  }
}

/**
 * FINAL_RANKINGSメッセージ処理
 */
function handleFinalRankings(params, callbacks) {
  console.log('FINAL_RANKINGS処理開始');
  console.log('最終順位を受信:', params);
  
  if (params.rankings) {
    try {
      const rankingsText = parseRankings(params.rankings);
      console.log('parseRankings結果:', rankingsText);
      log(`最終順位: ${rankingsText}`, 'final-rankings');
      
      if (callbacks.onFinalRankings) {
        callbacks.onFinalRankings(params.rankings);
      }
    } catch (error) {
      console.error('FINAL_RANKINGS処理エラー:', error);
      logError(`順位表示エラー: ${error.message}`);
    }
  }
}

/**
 * 順位情報をパースして読みやすい形式に変換
 * @param {string} rankingsStr - playerId1:rank1:name1,playerId2:rank2:name2,...
 * @returns {string} 順位テキスト
 */
function parseRankings(rankingsStr) {
  const rankings = [];
  const entries = rankingsStr.split(',');
  
  for (const entry of entries) {
    const parts = entry.split(':');
    if (parts.length >= 3) {
      const playerId = parts[0];
      const rank = parts[1];
      const name = parts.slice(2).join(':'); // 名前にコロンが含まれる場合に対応
      rankings.push({
        rank: parseInt(rank),
        name: name,
        playerId: playerId,
      });
    }
  }
  
  // 順位順にソート
  rankings.sort((a, b) => a.rank - b.rank);
  
  // 文字列に変換
  return rankings.map(r => `${r.rank}位: ${r.name}`).join(', ');
}
