/**
 * main.js
 * アプリケーションのエントリーポイント
 * すべてのモジュールを統合し、UIイベントを管理します
 */

import * as websocket from './core/websocket.js';
import * as gameState from './core/gameState.js';
import { renderHand, handleCardClick } from './components/HandComponent.js';
import { renderField } from './components/FieldComponent.js';
import { renderPlayersInfo } from './components/PlayerInfoComponent.js';
import { renderGameEffects } from './components/GameEffectsComponent.js';
import { displayFinalRankings } from './components/RankingsComponent.js';
import { clearLog } from './utils/logger.js';

/**
 * UIコールバック関数
 */
const callbacks = {
  /**
   * 接続状態変更時
   */
  onConnectionChange: (connected) => {
    updateConnectionStatus(connected);
  },
  
  /**
   * プレイヤーID更新時
   */
  onPlayerIdUpdate: (playerId) => {
    document.getElementById('playerId').textContent = playerId;
  },
  
  /**
   * 部屋情報更新時
   */
  onRoomUpdate: (roomId) => {
    document.getElementById('roomId').textContent = roomId;
    document.getElementById('startGameBtn').disabled = false;
  },
  
  /**
   * ゲーム開始時
   */
  onGameStarted: () => {
    document.getElementById('playBtn').disabled = false;
    document.getElementById('passBtn').disabled = false;
    document.getElementById('autoPlayBtn').disabled = false;
  },
  
  /**
   * ゲーム終了時
   */
  onGameFinished: () => {
    document.getElementById('playBtn').disabled = true;
    document.getElementById('passBtn').disabled = true;
    document.getElementById('autoPlayBtn').disabled = true;
  },
  
  /**
   * 自動プレイ状態変更時
   */
  onAutoPlayChanged: (enabled) => {
    updateAutoPlayButton(enabled);
  },
  
  /**
   * 最終順位表示時
   */
  onFinalRankings: (rankingsStr) => {
    displayFinalRankings(rankingsStr);
  },
};

/**
 * 接続処理
 */
window.connect = async function() {
  const playerName = document.getElementById('playerName').value || 'Player';
  
  try {
    await websocket.connect(playerName, callbacks);
  } catch (error) {
    console.error('接続に失敗しました:', error);
  }
};

/**
 * 切断処理
 */
window.disconnect = function() {
  websocket.disconnect();
};

/**
 * 部屋に入る
 */
window.enterRoom = function() {
  const roomId = document.getElementById('roomIdInput').value.trim();
  const playerName = document.getElementById('playerName').value || 'Player';
  
  websocket.enterRoom(roomId, playerName);
};

/**
 * ゲーム開始
 */
window.startGame = function() {
  websocket.startGame();
};

/**
 * カードをプレイ
 */
window.playMove = function() {
  // 選択されたカードがあればそれを使用、なければ入力フィールドを使用
  let cardsToPlay = [];
  
  const selectedCards = gameState.getSelectedCards();
  if (selectedCards.length > 0) {
    cardsToPlay = selectedCards;
  } else {
    const input = document.getElementById('moveInput').value.trim();
    if (input) {
      cardsToPlay = input.split(',').map(c => c.trim()).filter(c => c.length > 0);
    }
  }
  
  if (cardsToPlay.length > 0) {
    websocket.playMove(cardsToPlay);
    document.getElementById('moveInput').value = '';
  }
};

/**
 * パス
 */
window.pass = function() {
  websocket.pass();
  renderHand(); // 手札を再描画（選択解除を反映）
};

/**
 * 自動プレイ切り替え
 */
window.toggleAutoPlay = function() {
  const currentState = gameState.isAutoPlayEnabled();
  websocket.toggleAutoPlay(!currentState);
};

/**
 * ハートビート送信
 */
window.sendHeartbeat = function() {
  websocket.sendHeartbeat();
};

/**
 * ログクリア
 */
window.clearLog = function() {
  clearLog();
};

/**
 * 接続状態の表示を更新
 */
function updateConnectionStatus(connected) {
  const statusSpan = document.getElementById('connectionStatus');
  statusSpan.textContent = connected ? '接続中' : '切断';
  statusSpan.className = connected ? 'connected' : 'disconnected';
  
  // ボタンの有効/無効状態を更新
  document.getElementById('connectBtn').disabled = connected;
  document.getElementById('disconnectBtn').disabled = !connected;
  document.getElementById('enterRoomBtn').disabled = !connected;
}

/**
 * 自動プレイボタンの表示を更新
 */
function updateAutoPlayButton(enabled) {
  const autoPlayBtn = document.getElementById('autoPlayBtn');
  if (enabled) {
    autoPlayBtn.textContent = '自動プレイ停止';
    autoPlayBtn.classList.add('active');
  } else {
    autoPlayBtn.textContent = '自動プレイ開始';
    autoPlayBtn.classList.remove('active');
  }
}

/**
 * ページ離脱時の処理
 */
window.addEventListener('beforeunload', function() {
  websocket.disconnect();
});

/**
 * 初期化処理
 */
document.addEventListener('DOMContentLoaded', function() {
  console.log('大富豪ゲームクライアント初期化完了');
  
  // 初期状態を設定
  updateConnectionStatus(false);
});
