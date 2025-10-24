/**
 * websocket.js
 * WebSocket接続を管理するモジュール
 */

import * as gameState from './gameState.js';
import { handleMessage } from './messageHandler.js';
import { log, logError, logConnected, logDisconnected } from '../utils/logger.js';
import { getWebSocketUrl } from '../config.js';

/**
 * WebSocket接続を確立
 * @param {string} playerName - プレイヤー名
 * @param {Object} callbacks - UIコールバック関数
 * @returns {Promise<WebSocket>}
 */
export function connect(playerName, callbacks = {}) {
  return new Promise((resolve, reject) => {
    try {
      const wsUrl = getWebSocketUrl();
      console.log(`WebSocket接続先: ${wsUrl}`);
      
      const ws = new WebSocket(wsUrl);
      
      ws.onopen = function() {
        logConnected();
        gameState.setWebSocket(ws);
        
        // HELLO送信
        const resumeToken = gameState.getResumeToken();
        const helloMsg = `type=HELLO name=${playerName}${resumeToken ? ` resumeToken=${resumeToken}` : ''}`;
        ws.send(helloMsg);
        log(`送信: ${helloMsg}`);
        
        if (callbacks.onConnectionChange) {
          callbacks.onConnectionChange(true);
        }
        
        resolve(ws);
      };
      
      ws.onmessage = function(event) {
        handleMessage(event.data, callbacks);
      };
      
      ws.onclose = function() {
        logDisconnected();
        gameState.setWebSocket(null);
        
        if (callbacks.onConnectionChange) {
          callbacks.onConnectionChange(false);
        }
      };
      
      ws.onerror = function(error) {
        logError(`WebSocketエラー: ${error}`);
        reject(error);
      };
      
    } catch (error) {
      logError(`接続エラー: ${error}`);
      reject(error);
    }
  });
}

/**
 * WebSocket接続を切断
 */
export function disconnect() {
  const ws = gameState.getWebSocket();
  if (ws) {
    ws.close();
    gameState.setWebSocket(null);
  }
}

/**
 * メッセージを送信
 * @param {string} message 
 * @returns {boolean} 送信成功したかどうか
 */
export function send(message) {
  const ws = gameState.getWebSocket();
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.send(message);
    log(`送信: ${message}`);
    return true;
  }
  logError('WebSocketが接続されていません');
  return false;
}

/**
 * 部屋を作成または参加
 * @param {string} roomId - 部屋ID（空の場合は新規作成）
 * @param {string} playerName - プレイヤー名
 */
export function enterRoom(roomId, playerName) {
  if (roomId) {
    // 部屋IDが指定されている場合：JOIN_OR_CREATE
    const msg = `type=JOIN_OR_CREATE roomId=${roomId} name=${playerName} seats=4 ruleset=MVP`;
    send(msg);
  } else {
    // 部屋IDが空の場合：通常の部屋作成
    const msg = 'type=CREATE_ROOM seats=4 ruleset=MVP';
    send(msg);
  }
}

/**
 * ゲームを開始
 */
export function startGame() {
  const roomId = gameState.getCurrentRoomId();
  if (roomId) {
    const msg = `type=START roomId=${roomId}`;
    send(msg);
  } else {
    logError('部屋に参加していません');
  }
}

/**
 * カードをプレイ
 * @param {Array<string>} cards - プレイするカード配列
 */
export function playMove(cards) {
  const roomId = gameState.getCurrentRoomId();
  if (!roomId) {
    logError('部屋に参加していません');
    return;
  }
  
  if (!cards || cards.length === 0) {
    logError('カードを選択してください');
    return;
  }
  
  // カード配列をmove形式に変換
  const move = formatMove(cards);
  const msg = `type=PLAY roomId=${roomId} move=${move}`;
  send(msg);
}

/**
 * パス
 */
export function pass() {
  const roomId = gameState.getCurrentRoomId();
  if (roomId) {
    const msg = `type=PASS roomId=${roomId}`;
    send(msg);
    gameState.clearSelection();
  } else {
    logError('部屋に参加していません');
  }
}

/**
 * 自動プレイの切り替え
 * @param {boolean} enable - 有効化するかどうか
 */
export function toggleAutoPlay(enable) {
  const msg = `type=AUTO_PLAY enable=${enable}`;
  send(msg);
}

/**
 * ハートビート送信
 */
export function sendHeartbeat() {
  const msg = 'type=HEARTBEAT';
  send(msg);
}

/**
 * カード配列をmove形式に変換
 * @param {Array<string>} cards 
 * @returns {string}
 */
function formatMove(cards) {
  const count = cards.length;
  
  if (count === 1) {
    return `SINGLE:${cards[0]}`;
  } else if (count === 2) {
    return `PAIR:${cards.join(',')}`;
  } else if (count === 3) {
    return `TRIPLE:${cards.join(',')}`;
  } else if (count === 4) {
    return `QUADRUPLE:${cards.join(',')}`;
  } else if (count >= 3) {
    // 3枚以上は連続とみなす（実際の検証はサーバー側で）
    return `SEQUENCE:${cards.join(',')}`;
  }
  
  return cards.join(','); // フォールバック
}

/**
 * WebSocket接続状態を取得
 * @returns {boolean}
 */
export function isConnected() {
  const ws = gameState.getWebSocket();
  return ws && ws.readyState === WebSocket.OPEN;
}
